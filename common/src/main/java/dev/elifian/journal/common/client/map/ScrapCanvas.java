package dev.elifian.journal.common.client.map;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapOverlay;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.gui.JournalControls;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.gui.RenderTargets;
import dev.elifian.journal.common.client.marker.MarkerOverlay;
import dev.elifian.journal.common.client.scrap.ClientScraps;
import dev.elifian.journal.common.client.scrap.ScrapClientSettings;
import dev.elifian.journal.common.client.stroke.StrokeOverlay;
import dev.elifian.journal.common.scrap.ScrapArea;
import dev.elifian.journal.common.scrap.ScrapSnapshot;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.render.GuiSplits;
//$$ import dev.elifian.journal.common.client.render.ImageTextures;
//$$ import dev.elifian.journal.common.client.render.GuiTarget;
//$$ import dev.elifian.journal.common.client.render.TargetPass;
//$$ import net.minecraft.client.gui.navigation.ScreenRectangle;
//#else
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.elifian.journal.common.client.gui.OffscreenPass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif

public final class ScrapCanvas {

    public static final NineSlice PAPER = NineSlice.art("scrap/paper", 40, 8, NineSlice.Fill.TILE);
    private static final float PICTURE_UNITS = 128.0f;
    public static final float PAPER_TEXEL = 1.0f / (PICTURE_UNITS * JournalSprites.ART_SCALE);
    private static final int PICTURES_PER_TICK = 2;
    private static final Map<UUID, Picture> PICTURES = new LinkedHashMap<>(16, 0.75f, true);
    private static final Set<UUID> WANTED = new LinkedHashSet<>();
    private static @Nullable RenderTarget canvas;

    private ScrapCanvas() {
    }

    public static @Nullable Picture picture(UUID id) {
        Picture picture = PICTURES.get(id);
        if (picture == null || picture.generation() != TileTextures.generation() || !TileTints.same(picture.tints())) {
            WANTED.add(id);
        }
        return picture;
    }

    public static void tick() {
        Iterator<UUID> wanted = WANTED.iterator();
        int drawn = 0;
        while (wanted.hasNext() && drawn < PICTURES_PER_TICK) {
            UUID id = wanted.next();
            ScrapSnapshot snapshot = ClientScraps.snapshot(id);
            if (snapshot == null) continue;
            draw(id, snapshot);
            drawn++;
        }
        WANTED.clear();
        while (PICTURES.size() > ScrapClientSettings.pictureCache) release(PICTURES.keySet().iterator().next());
    }

    public static void clear() {
        while (!PICTURES.isEmpty()) release(PICTURES.keySet().iterator().next());
        WANTED.clear();
    }

    private static void release(UUID id) {
//#if MC >= 26.1
        //$$ ImageTextures.release(PICTURES.remove(id).texture());
//#else
        Minecraft.getInstance().getTextureManager().release(PICTURES.remove(id).texture());
//#endif
    }

    private static void emitTiles(ScrapSnapshot snapshot, Projection view, int step) {
        ScrapArea area = snapshot.area();
        int firstChunkX = Math.floorDiv(area.minChunkX(), step) * step;
        int firstChunkZ = Math.floorDiv(area.minChunkZ(), step) * step;
        int columns = (Math.floorDiv(area.maxChunkX(), step) * step - firstChunkX) / step + 1;
        int rows = (Math.floorDiv(area.maxChunkZ(), step) * step - firstChunkZ) / step + 1;
        int stride = columns + 2;
        short[] grid = new short[stride * (rows + 2)];
        for (int row = 0; row < rows + 2; row++) {
            int chunkZ = Math.clamp(firstChunkZ + (row - 1) * step, area.minChunkZ() - 1, area.maxChunkZ() + 1);
            for (int column = 0; column < stride; column++) {
                grid[row * stride + column] = snapshot.tile(Math.clamp(firstChunkX + (column - 1) * step, area.minChunkX() - 1, area.maxChunkX() + 1), chunkZ);
            }
        }
        float[] xs = new float[columns * 2 + 1];
        float[] zs = new float[rows * 2 + 1];
        double quarterBlocks = (double) MapRenderer.QUARTER_BLOCKS * step;
        for (int i = 0; i < xs.length; i++) {
            xs[i] = (float) view.screenX(firstChunkX * (double) MapRenderer.CHUNK_BLOCKS + i * quarterBlocks);
        }
        for (int i = 0; i < zs.length; i++) {
            zs[i] = (float) view.screenY(firstChunkZ * (double) MapRenderer.CHUNK_BLOCKS + i * quarterBlocks);
        }
        TextureSet[] palette = new TextureSet[snapshot.palette().size()];
        for (int i = 0; i < palette.length; i++) palette[i] = TileTextures.set(snapshot.palette().get(i));
        Autotile.emit(grid, columns, rows, palette, area.dimension(), snapshot.palette(), firstChunkX, firstChunkZ, step, xs, zs);
    }

    public record Picture(ResourceLocation texture, int width, int height, int generation, long[] tints, int edge, int originX, int originZ, float blockPixels) {

        public float u(double worldX) {
            return (float) ((edge + (worldX - originX) * blockPixels) / width);
        }

        public float v(double worldZ) {
            return (float) ((edge + (worldZ - originZ) * blockPixels) / height);
        }
    }

    private record Projection(ScrapArea area, int originX, int originZ, double scale, double edge, double contentWidth, double contentHeight) implements MapProjection {

        @Override
        public ResourceKey<Level> dimension() {
            return area.dimension();
        }

        @Override
        public double screenX(double worldX) {
            return edge + (worldX - originX) * scale;
        }

        @Override
        public double screenY(double worldZ) {
            return edge + (worldZ - originZ) * scale;
        }

        @Override
        public double worldX(double screenX) {
            return originX + (screenX - edge) / scale;
        }

        @Override
        public double worldZ(double screenY) {
            return originZ + (screenY - edge) / scale;
        }

        @Override
        public int left() {
            return Mth.floor(edge);
        }

        @Override
        public int top() {
            return Mth.floor(edge);
        }

        @Override
        public int width() {
            return Mth.ceil(contentWidth);
        }

        @Override
        public int height() {
            return Mth.ceil(contentHeight);
        }

        @Override
        public boolean compact() {
            return true;
        }

        @Override
        public MapKind kind() {
            return MapKind.SCRAP;
        }
    }

//#if MC >= 26.1
    //$$ private static void draw(UUID id, ScrapSnapshot snapshot) {
        //$$ ScrapArea area = snapshot.area();
        //$$ MapRenderer.PictureGrid grid = MapRenderer.pictureGrid(area.x(), area.z(), area.x() + area.width(), area.z() + area.height(), ScrapClientSettings.pictureSize, Integer.MAX_VALUE);
        //$$ float blockPixels = (float) grid.texelPixels() / grid.step();
        //$$ float edge = PAPER.borderWidth();
        //$$ int edgePixels = Math.max(1, Math.round(edge * ScrapClientSettings.pictureSize / PICTURE_UNITS));
        //$$ float pixel = edgePixels / edge;
        //$$ int width = grid.contentWidth() + 2 * edgePixels;
        //$$ int height = grid.contentHeight() + 2 * edgePixels;
        //$$ RenderTarget target = canvas = RenderTargets.sized(canvas, width, height, false);
        //$$ TargetPass.clear(target);
        //$$ Projection view = new Projection(area, grid.originX(), grid.originZ(), blockPixels / pixel, edge, grid.contentWidth() / pixel, grid.contentHeight() / pixel);
        //$$ MapOverlay.Clearings clearings = MapRenderer.clearings(1.0f);
        //$$ MarkerOverlay.clear(clearings, view, snapshot.markers(), null);
        //$$ for (MapOverlay overlay : JournalApi.overlays()) overlay.clearings(view, clearings);
        //$$ ScreenRectangle clip = new ScreenRectangle(edgePixels, edgePixels, grid.contentWidth(), grid.contentHeight());
        //$$ GuiTarget.draw(target, 0.0f, 0.0f, width / pixel, height / pixel, graphics -> drawPicture(graphics, target, clip, snapshot, view, grid.step(), pixel));
        //$$ NativeImage image = TargetPass.read(target, 0, 0, width, height);
        //$$ ResourceLocation texture = WanderersJournal.id("scrap/" + id);
        //$$ ImageTextures.register(texture, image);
        //$$ PICTURES.put(id, new Picture(texture, width, height, TileTextures.generation(), TileTints.stamps(), edgePixels, grid.originX(), grid.originZ(), blockPixels));
    //$$ }
//$$
    //$$ private static void drawPicture(GuiGraphics graphics, RenderTarget target, ScreenRectangle clip, ScrapSnapshot snapshot, Projection view, int step, float pixel) {
        //$$ PAPER.draw(graphics, 0.0f, 0.0f, target.width / pixel, target.height / pixel, 1.0f);
        //$$ graphics.pose().pushPose();
        //$$ graphics.pose().scale(1.0f / pixel);
        //$$ graphics.enableScissor(clip.left(), clip.top(), clip.right(), clip.bottom());
        //$$ graphics.pose().popPose();
        //$$ GuiSplits.split(graphics, () -> MapRenderer.drawTiles(target, clip, 0.0f, target.width / pixel, target.height / pixel, 0.0f, () -> emitTiles(snapshot, view, step)));
        //$$ for (MapOverlay overlay : JournalApi.overlays()) overlay.renderGround(graphics, view, 1.0f);
        //$$ StrokeOverlay.draw(graphics, view, snapshot.strokes());
        //$$ MarkerOverlay.draw(graphics, view, snapshot.markers(), null, null);
        //$$ for (MapOverlay overlay : JournalApi.overlays()) {
            //$$ overlay.render(graphics, view, JournalControls.NO_POINTER, JournalControls.NO_POINTER, 1.0f);
        //$$ }
        //$$ graphics.disableScissor();
    //$$ }
//#else
    private static void draw(UUID id, ScrapSnapshot snapshot) {
        ScrapArea area = snapshot.area();
        MapRenderer.PictureGrid grid = MapRenderer.pictureGrid(area.x(), area.z(), area.x() + area.width(), area.z() + area.height(), ScrapClientSettings.pictureSize, Integer.MAX_VALUE);
        float blockPixels = (float) grid.texelPixels() / grid.step();
        float edge = PAPER.borderWidth();
        int edgePixels = Math.max(1, Math.round(edge * ScrapClientSettings.pictureSize / PICTURE_UNITS));
        float pixel = edgePixels / edge;
        int width = grid.contentWidth() + 2 * edgePixels;
        int height = grid.contentHeight() + 2 * edgePixels;
        Minecraft minecraft = Minecraft.getInstance();
        OffscreenPass pass = new OffscreenPass();
        RenderTarget target = canvas = RenderTargets.sized(canvas, width, height, false, GlConst.GL_NEAREST);
        target.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        target.clear(Minecraft.ON_OSX);
        OffscreenPass.project(0.0f, width / pixel, height / pixel, 0.0f);
        target.bindWrite(true);
        GuiGraphics graphics = new GuiGraphics(minecraft, minecraft.renderBuffers().bufferSource());
        PAPER.draw(graphics, 0.0f, 0.0f, width / pixel, height / pixel, 1.0f);
        Projection view = new Projection(area, grid.originX(), grid.originZ(), blockPixels / pixel, edge, grid.contentWidth() / pixel, grid.contentHeight() / pixel);
        RenderSystem.enableScissor(edgePixels, edgePixels, grid.contentWidth(), grid.contentHeight());
        MapOverlay.Clearings clearings = MapRenderer.clearings(1.0f);
        MarkerOverlay.clear(clearings, view, snapshot.markers(), null);
        for (MapOverlay overlay : JournalApi.overlays()) overlay.clearings(view, clearings);
        MapRenderer.drawTiles(target, () -> emitTiles(snapshot, view, grid.step()));
        for (MapOverlay overlay : JournalApi.overlays()) overlay.renderGround(graphics, view, 1.0f);
        StrokeOverlay.draw(graphics, view, snapshot.strokes());
        MarkerOverlay.draw(graphics, view, snapshot.markers(), null, null);
        for (MapOverlay overlay : JournalApi.overlays()) {
            overlay.render(graphics, view, JournalControls.NO_POINTER, JournalControls.NO_POINTER, 1.0f);
        }
        graphics.flush();
        RenderSystem.disableScissor();
        NativeImage image = new NativeImage(width, height, false);
        RenderSystem.bindTexture(target.getColorTextureId());
        image.downloadTexture(0, false);
        image.flipY();
        ResourceLocation texture = WanderersJournal.id("scrap/" + id);
        minecraft.getTextureManager().register(texture, new DynamicTexture(image));
        PICTURES.put(id, new Picture(texture, width, height, TileTextures.generation(), TileTints.stamps(), edgePixels, grid.originX(), grid.originZ(), blockPixels));
        pass.end();
    }
//#endif
}
