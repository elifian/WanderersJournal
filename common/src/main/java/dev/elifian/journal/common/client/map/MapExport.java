package dev.elifian.journal.common.client.map;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapOverlay;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.JournalControls;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalToast;
import dev.elifian.journal.common.client.gui.NoticeIcons;
import dev.elifian.journal.common.client.gui.RenderTargets;
import dev.elifian.journal.common.map.RegionPos;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.notice.JournalNotice;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import net.minecraft.FileUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import com.mojang.blaze3d.buffers.GpuBuffer;
//$$ import com.mojang.blaze3d.systems.GpuDevice;
//$$ import dev.elifian.journal.common.client.render.GuiSplits;
//$$ import dev.elifian.journal.common.client.render.GuiTarget;
//$$ import dev.elifian.journal.common.client.render.TargetPass;
//$$ import java.util.ArrayList;
//$$ import java.util.List;
//$$ import net.minecraft.client.gui.navigation.ScreenRectangle;
//#else
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.elifian.journal.common.client.gui.OffscreenPass;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL32;
//#endif
//#if MC >= 26.2
//$$ import com.mojang.blaze3d.buffers.GpuBufferSlice;
//#endif

public final class MapExport {

    private static final int PIECE = 256;
    private static final int PIECE_BYTES = PIECE * PIECE * PngStream.PIXEL_BYTES;
    private static final int STRIP_BYTES = 16 << 20;
    private static final int READBACKS = 8;
    private static final int MAX_TEXEL_PIXELS = 2;
    private static final long NANOS_PER_MILLI = 1_000_000L;
    private static final int PERCENT = 100;
    private static final String UNNAMED_WORLD = "world";
//#if MC < 26.1
    private static final PackState READ_BACK = new PackState(0, PngStream.PIXEL_BYTES, 0, 0, 0);
//#endif

    private static @Nullable Job job;
    private static @Nullable MapPictureFile writer;
    private static @Nullable RenderTarget canvas;
    private static @Nullable JournalToast toast;

    static {
        MapPictureFile.removeUnfinished();
    }

    private MapExport() {
    }

    public static boolean running() {
        return job != null || writer != null && writer.writing();
    }

    public static float progress() {
        return job == null ? 1.0f : (float) job.copied / job.pieces();
    }

    public static void start(ResourceKey<Level> dimension) {
        if (running()) return;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        Bounds bounds = explored(dimension);
        if (bounds == null) {
            JournalToast.notice(JournalNotice.Kind.MAP, WanderersJournal.text("map.export.empty"));
            return;
        }
        double pixel = minecraft.getWindow().getGuiScale();
        float edge = ScrapCanvas.PAPER.borderWidth();
        int edgePixels = Math.max(1, Math.round((float) (edge * pixel)));
        int room = MapSettings.exportMaxSize - 2 * edgePixels - MAX_TEXEL_PIXELS;
        int reach = room * MapRenderer.MAX_STEP;
        int minX = crop(bounds.minChunkX() * MapRenderer.CHUNK_BLOCKS, (bounds.maxChunkX() + 1) * MapRenderer.CHUNK_BLOCKS, JournalApi.worldWrap().wrapX(dimension, player.getX()), reach);
        int minZ = crop(bounds.minChunkZ() * MapRenderer.CHUNK_BLOCKS, (bounds.maxChunkZ() + 1) * MapRenderer.CHUNK_BLOCKS, JournalApi.worldWrap().wrapZ(dimension, player.getZ()), reach);
        int maxX = Math.min((bounds.maxChunkX() + 1) * MapRenderer.CHUNK_BLOCKS, minX + reach);
        int maxZ = Math.min((bounds.maxChunkZ() + 1) * MapRenderer.CHUNK_BLOCKS, minZ + reach);
        MapRenderer.PictureGrid grid = MapRenderer.pictureGrid(minX, minZ, maxX, maxZ, room, MAX_TEXEL_PIXELS);
        Picture picture = new Picture(dimension, grid.originX(), grid.originZ(), grid.step(), (double) grid.texelPixels() / grid.step() / pixel, pixel, edgePixels, grid.contentWidth(), grid.contentHeight());
        writer = new MapPictureFile(fileName(minecraft, dimension), picture.width(), picture.height());
        job = new Job(picture, writer);
        toast = JournalToast.lasting(NoticeIcons.export(), WanderersJournal.text("map.export.toast"), WanderersJournal.text("map.export.progress", 0));
    }

    public static void frame() {
        Job running = job;
        if (running == null) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.level.dimension().equals(running.picture.dimension()) || !ClientModules.enabled(JournalModule.EXPORT)) {
            stop(running);
            running.file.cancel();
            failed(WanderersJournal.text("map.export.cancelled"));
            return;
        }
        if (running.file.failed()) {
            stop(running);
            return;
        }
//#if MC < 26.1
        PackState saved = PackState.current();
//#endif
        long deadline = System.nanoTime() + MapSettings.exportFrameMillis * NANOS_PER_MILLI;
//#if MC < 26.1
        READ_BACK.apply();
//#endif
        running.collect();
        running.handOver();
        while (running.drawable() && System.nanoTime() < deadline) draw(minecraft, running);
//#if MC < 26.1
        saved.apply();
//#endif
        if (running.done()) {
            stop(running);
            return;
        }
        int percent = Mth.floor(progress() * PERCENT);
        if (percent == running.shownPercent) return;
        running.shownPercent = percent;
        toast.progress(WanderersJournal.text("map.export.progress", percent), progress());
    }

    public static void close() {
        if (job != null) stop(job);
        if (writer == null) return;
        writer.cancel();
        writer.awaitEnd();
    }

    static void saved(Component link) {
        Minecraft.getInstance().gui.getChat().addMessage(WanderersJournal.text("map.export.saved", link));
        finish(WanderersJournal.text("map.export.done"));
    }

    static void failed(Component reason) {
        JournalSounds.cancel();
        finish(reason);
    }

    private static void finish(Component outcome) {
        toast.close();
        toast = null;
        JournalToast.notice(JournalNotice.Kind.MAP, outcome);
    }

    private static void stop(Job running) {
        running.release();
        job = null;
    }

    private static String fileName(Minecraft minecraft, ResourceKey<Level> dimension) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        ServerData remote = minecraft.getCurrentServer();
        String world = server != null ? server.getWorldData().getLevelName() : remote != null ? remote.name : UNNAMED_WORLD;
        ResourceLocation id = dimension.location();
        String place = id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? id.getPath() : id.getNamespace() + "_" + id.getPath();
        return FileUtil.sanitizeName(world + "_" + place + "_" + Util.getFilenameFormattedDateTime());
    }

    private static int crop(int min, int max, double centre, int reach) {
        if (max - min <= reach) return min;
        return Math.clamp(Mth.floor(centre) - reach / 2, min, max - reach);
    }

    private static @Nullable Bounds explored(ResourceKey<Level> dimension) {
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (Long2ObjectMap.Entry<ClientMapCache.Region> entry : Long2ObjectMaps.fastIterable(ClientMapCache.regions(dimension))) {
            int regionX = ChunkPos.getX(entry.getLongKey());
            int regionZ = ChunkPos.getZ(entry.getLongKey());
            for (int index = 0; index < RegionPos.CHUNKS; index++) {
                if (entry.getValue().tile(index) == 0) continue;
                int chunkX = RegionPos.chunkX(regionX, index);
                int chunkZ = RegionPos.chunkZ(regionZ, index);
                minX = Math.min(minX, chunkX);
                minZ = Math.min(minZ, chunkZ);
                maxX = Math.max(maxX, chunkX);
                maxZ = Math.max(maxZ, chunkZ);
            }
        }
        return minX > maxX ? null : new Bounds(minX, minZ, maxX, maxZ);
    }

    private record Bounds(int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
    }

    private record Picture(ResourceKey<Level> dimension, int originX, int originZ, int step, double scale, double pixel, int edgePixels, int contentWidth, int contentHeight) {

        int width() {
            return contentWidth + 2 * edgePixels;
        }

        int height() {
            return contentHeight + 2 * edgePixels;
        }

        double edge() {
            return edgePixels / pixel;
        }
    }

    private record PieceView(Picture picture, int left, int top, int right, int bottom) implements MapProjection {

        @Override
        public ResourceKey<Level> dimension() {
            return picture.dimension();
        }

        @Override
        public double scale() {
            return picture.scale();
        }

        @Override
        public double screenX(double worldX) {
            return picture.edge() + (worldX - picture.originX()) * picture.scale();
        }

        @Override
        public double screenY(double worldZ) {
            return picture.edge() + (worldZ - picture.originZ()) * picture.scale();
        }

        @Override
        public double worldX(double screenX) {
            return picture.originX() + (screenX - picture.edge()) / picture.scale();
        }

        @Override
        public double worldZ(double screenY) {
            return picture.originZ() + (screenY - picture.edge()) / picture.scale();
        }

        @Override
        public int width() {
            return right - left;
        }

        @Override
        public int height() {
            return bottom - top;
        }

        @Override
        public boolean compact() {
            return false;
        }

        @Override
        public MapKind kind() {
            return MapKind.EXPORT;
        }
    }

    private static final class Job {

        private final Picture picture;
        private final MapPictureFile file;
        private final int columns;
        private final int rows;
        private final int stripPieceRows;
//#if MC >= 26.1
        //$$ private final List<GpuBuffer> buffers = new ArrayList<>();
        //$$ private final ArrayDeque<GpuBuffer> freeBuffers = new ArrayDeque<>();
//#else
        private final IntArrayList buffers = new IntArrayList();
        private final IntArrayList freeBuffers = new IntArrayList();
//#endif
        private final ArrayDeque<ReadBack> pending = new ArrayDeque<>();
        private int next;
        private int copied;
        private int stripFirstRow;
        private byte @Nullable [] strip;
        private int stripCopied;
        private byte @Nullable [] full;
        private int shownPercent = -1;
//#if MC >= 26.1
        //$$ private int ready;
//#endif

        private Job(Picture picture, MapPictureFile file) {
            this.picture = picture;
            this.file = file;
            columns = Mth.positiveCeilDiv(picture.width(), PIECE);
            rows = Mth.positiveCeilDiv(picture.height(), PIECE);
            stripPieceRows = Math.max(1, STRIP_BYTES / (picture.width() * PngStream.PIXEL_BYTES * PIECE));
            allocate();
            strip = new byte[stripRows() * picture.width() * PngStream.PIXEL_BYTES];
        }

        private int pieces() {
            return columns * rows;
        }

        private boolean done() {
            return stripFirstRow >= rows;
        }

        private boolean drawable() {
            return strip != null && next < pieces() && !freeBuffers.isEmpty() && next / columns < stripFirstRow + stripPieceRows;
        }

        private int stripRows() {
            return Math.min(stripPieceRows * PIECE, picture.height() - stripFirstRow * PIECE);
        }

        private void copy(int index, ByteBuffer pixels) {
            int pieceX = index % columns * PIECE;
            int pieceY = index / columns * PIECE;
            int width = Math.min(PIECE, picture.width() - pieceX) * PngStream.PIXEL_BYTES;
            int height = Math.min(PIECE, picture.height() - pieceY);
            int rowBytes = picture.width() * PngStream.PIXEL_BYTES;
            int top = pieceY - stripFirstRow * PIECE;
            for (int row = 0; row < height; row++) {
                pixels.get((PIECE - 1 - row) * PIECE * PngStream.PIXEL_BYTES, strip, (top + row) * rowBytes + pieceX * PngStream.PIXEL_BYTES, width);
            }
            copied++;
            stripCopied++;
            if (stripCopied < columns * Mth.positiveCeilDiv(stripRows(), PIECE)) return;
            full = strip;
            strip = null;
        }

        private void handOver() {
            if (full == null || !file.offer(full, stripRows())) return;
            full = null;
            stripCopied = 0;
            stripFirstRow += stripPieceRows;
            if (!done()) strip = new byte[stripRows() * picture.width() * PngStream.PIXEL_BYTES];
        }

//#if MC >= 26.1
        //$$ private void allocate() {
            //$$ GpuDevice device = RenderSystem.getDevice();
            //$$ for (int count = 0; count < READBACKS; count++) {
                //$$ GpuBuffer buffer = device.createBuffer(() -> "Wanderer's Journal export", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, PIECE_BYTES);
                //$$ buffers.add(buffer);
                //$$ freeBuffers.add(buffer);
            //$$ }
        //$$ }
//$$
        //$$ private void readBack(int index, RenderTarget target) {
            //$$ GpuBuffer buffer = freeBuffers.pop();
            //$$ copyToBuffer(target, buffer);
            //$$ pending.add(new ReadBack(index, buffer));
        //$$ }
//$$
        //$$ private void collect() {
            //$$ for (; ready > 0; ready--) {
                //$$ ReadBack readBack = pending.removeFirst();
                //$$ copyBack(readBack);
                //$$ freeBuffers.add(readBack.buffer());
            //$$ }
        //$$ }
//$$
        //$$ private void release() {
            //$$ pending.clear();
            //$$ for (GpuBuffer buffer : buffers) buffer.close();
        //$$ }
//#else
        private void allocate() {
        int bound = GlStateManager._getInteger(GL21.GL_PIXEL_PACK_BUFFER_BINDING);
        for (int count = 0; count < READBACKS; count++) {
            int buffer = GlStateManager._glGenBuffers();
            GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, buffer);
            GlStateManager._glBufferData(GL21.GL_PIXEL_PACK_BUFFER, PIECE_BYTES, GL15.GL_STREAM_READ);
            buffers.add(buffer);
            freeBuffers.add(buffer);
        }
        GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, bound);
        }

        private void readBack(int index) {
            int buffer = freeBuffers.popInt();
            GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, buffer);
            GlStateManager._readPixels(0, 0, PIECE, PIECE, GlConst.GL_RGBA, GlConst.GL_UNSIGNED_BYTE, 0L);
            GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
            pending.add(new ReadBack(index, buffer, GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0)));
        }

        private void collect() {
            while (!pending.isEmpty()) {
                ReadBack readBack = pending.peekFirst();
                if (GL32.glClientWaitSync(readBack.fence(), GL32.GL_SYNC_FLUSH_COMMANDS_BIT, 0L) == GL32.GL_TIMEOUT_EXPIRED) {
                    return;
                }
                pending.removeFirst();
                GL32.glDeleteSync(readBack.fence());
                GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, readBack.buffer());
                copy(readBack.index(), GlStateManager._glMapBuffer(GL21.GL_PIXEL_PACK_BUFFER, GL15.GL_READ_ONLY));
                GlStateManager._glUnmapBuffer(GL21.GL_PIXEL_PACK_BUFFER);
                GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
                freeBuffers.add(readBack.buffer());
            }
        }

        private void release() {
            for (ReadBack readBack : pending) GL32.glDeleteSync(readBack.fence());
            pending.clear();
            for (int index = 0; index < buffers.size(); index++) GlStateManager._glDeleteBuffers(buffers.getInt(index));
        }
//#endif
//#if MC >= 26.2
        //$$ private void copyBack(ReadBack readBack) {
            //$$ try (GpuBufferSlice.MappedView view = readBack.buffer().map(true, false)) {
                //$$ copy(readBack.index(), view.data());
            //$$ }
        //$$ }
//#elseif MC >= 26.1
        //$$ private void copyBack(ReadBack readBack) {
            //$$ try (GpuBuffer.MappedView view = RenderSystem.getDevice().createCommandEncoder().mapBuffer(readBack.buffer(), true, false)) {
                //$$ copy(readBack.index(), view.data());
            //$$ }
        //$$ }
//#endif
//#if MC >= 26.4
        //$$ private void copyToBuffer(RenderTarget target, GpuBuffer buffer) {
            //$$ RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(target.getColorTexture(), buffer, 0L, 0);
            //$$ RenderSystem.queueFencedTask(() -> ready++);
        //$$ }
//#elseif MC >= 26.1
        //$$ private void copyToBuffer(RenderTarget target, GpuBuffer buffer) {
            //$$ RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(target.getColorTexture(), buffer, 0L, () -> ready++, 0);
        //$$ }
//#endif
    }

//#if MC >= 26.1
    //$$ private static void draw(Minecraft minecraft, Job running) {
        //$$ Picture picture = running.picture;
        //$$ int index = running.next++;
        //$$ int pieceX = index % running.columns * PIECE;
        //$$ int pieceY = index / running.columns * PIECE;
        //$$ float pixel = (float) picture.pixel();
        //$$ RenderTarget target = canvas = RenderTargets.sized(canvas, PIECE, PIECE, false);
        //$$ TargetPass.clear(target);
        //$$ GuiTarget.draw(target, pieceX / pixel, pieceY / pixel, (pieceX + PIECE) / pixel, (pieceY + PIECE) / pixel, graphics -> drawPiece(graphics, target, picture, pieceX, pieceY));
        //$$ running.readBack(index, target);
    //$$ }
//$$
    //$$ private static void drawPiece(GuiGraphics graphics, RenderTarget target, Picture picture, int pieceX, int pieceY) {
        //$$ float pixel = (float) picture.pixel();
        //$$ ScrapCanvas.PAPER.draw(graphics, 0.0f, 0.0f, picture.width() / pixel, picture.height() / pixel, 1.0f);
        //$$ int clipLeft = Math.max(picture.edgePixels(), pieceX);
        //$$ int clipTop = Math.max(picture.edgePixels(), pieceY);
        //$$ int clipRight = Math.min(picture.edgePixels() + picture.contentWidth(), pieceX + PIECE);
        //$$ int clipBottom = Math.min(picture.edgePixels() + picture.contentHeight(), pieceY + PIECE);
        //$$ if (clipLeft >= clipRight || clipTop >= clipBottom) return;
        //$$ PieceView view = new PieceView(picture, Mth.floor(clipLeft / pixel), Mth.floor(clipTop / pixel), Mth.ceil(clipRight / pixel), Mth.ceil(clipBottom / pixel));
        //$$ graphics.pose().pushPose();
        //$$ graphics.pose().scale(1.0f / pixel);
        //$$ graphics.enableScissor(clipLeft, clipTop, clipRight, clipBottom);
        //$$ graphics.pose().popPose();
        //$$ MapOverlay.Clearings clearings = MapRenderer.clearings(1.0f);
        //$$ for (MapOverlay overlay : JournalApi.overlays()) overlay.clearings(view, clearings);
        //$$ ScreenRectangle clip = new ScreenRectangle(clipLeft - pieceX, pieceY + PIECE - clipBottom, clipRight - clipLeft, clipBottom - clipTop);
        //$$ GuiSplits.split(graphics, () -> MapRenderer.drawTiles(target, clip, pieceX / pixel, (pieceX + PIECE) / pixel, (pieceY + PIECE) / pixel, pieceY / pixel, () -> MapRenderer.emitTiles(view, picture.step())));
        //$$ for (MapOverlay overlay : JournalApi.overlays()) overlay.renderGround(graphics, view, 1.0f);
        //$$ for (MapOverlay overlay : JournalApi.overlays()) {
            //$$ overlay.render(graphics, view, JournalControls.NO_POINTER, JournalControls.NO_POINTER, 1.0f);
        //$$ }
        //$$ graphics.disableScissor();
    //$$ }
//$$
    //$$ private record ReadBack(int index, GpuBuffer buffer) {
    //$$ }
//#else
    private static void draw(Minecraft minecraft, Job running) {
        Picture picture = running.picture;
        int index = running.next++;
        int pieceX = index % running.columns * PIECE;
        int pieceY = index / running.columns * PIECE;
        float pixel = (float) picture.pixel();
        OffscreenPass pass = new OffscreenPass();
        RenderTarget target = canvas = RenderTargets.sized(canvas, PIECE, PIECE, false, GlConst.GL_NEAREST);
        target.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        target.clear(Minecraft.ON_OSX);
        OffscreenPass.project(pieceX / pixel, (pieceX + PIECE) / pixel, (pieceY + PIECE) / pixel, pieceY / pixel);
        target.bindWrite(true);
        GuiGraphics graphics = new GuiGraphics(minecraft, minecraft.renderBuffers().bufferSource());
        ScrapCanvas.PAPER.draw(graphics, 0.0f, 0.0f, picture.width() / pixel, picture.height() / pixel, 1.0f);
        graphics.flush();
        int clipLeft = Math.max(picture.edgePixels(), pieceX);
        int clipTop = Math.max(picture.edgePixels(), pieceY);
        int clipRight = Math.min(picture.edgePixels() + picture.contentWidth(), pieceX + PIECE);
        int clipBottom = Math.min(picture.edgePixels() + picture.contentHeight(), pieceY + PIECE);
        if (clipLeft < clipRight && clipTop < clipBottom) {
            PieceView view = new PieceView(picture, Mth.floor(clipLeft / pixel), Mth.floor(clipTop / pixel), Mth.ceil(clipRight / pixel), Mth.ceil(clipBottom / pixel));
            RenderSystem.enableScissor(clipLeft - pieceX, pieceY + PIECE - clipBottom, clipRight - clipLeft, clipBottom - clipTop);
            MapOverlay.Clearings clearings = MapRenderer.clearings(1.0f);
            for (MapOverlay overlay : JournalApi.overlays()) overlay.clearings(view, clearings);
            MapRenderer.drawTiles(target, () -> MapRenderer.emitTiles(view, picture.step()));
            for (MapOverlay overlay : JournalApi.overlays()) overlay.renderGround(graphics, view, 1.0f);
            for (MapOverlay overlay : JournalApi.overlays()) {
                overlay.render(graphics, view, JournalControls.NO_POINTER, JournalControls.NO_POINTER, 1.0f);
            }
            graphics.flush();
            RenderSystem.disableScissor();
        }
        target.bindWrite(false);
        running.readBack(index);
        pass.end();
    }

    private record ReadBack(int index, int buffer, long fence) {
    }

    private record PackState(int buffer, int alignment, int rowLength, int skipPixels, int skipRows) {

        static PackState current() {
            return new PackState(GlStateManager._getInteger(GL21.GL_PIXEL_PACK_BUFFER_BINDING), GlStateManager._getInteger(GL11.GL_PACK_ALIGNMENT), GlStateManager._getInteger(GL11.GL_PACK_ROW_LENGTH), GlStateManager._getInteger(GL11.GL_PACK_SKIP_PIXELS), GlStateManager._getInteger(GL11.GL_PACK_SKIP_ROWS));
        }

        void apply() {
            GlStateManager._glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, buffer);
            GlStateManager._pixelStore(GL11.GL_PACK_ALIGNMENT, alignment);
            GlStateManager._pixelStore(GL11.GL_PACK_ROW_LENGTH, rowLength);
            GlStateManager._pixelStore(GL11.GL_PACK_SKIP_PIXELS, skipPixels);
            GlStateManager._pixelStore(GL11.GL_PACK_SKIP_ROWS, skipRows);
        }
    }
//#endif
}
