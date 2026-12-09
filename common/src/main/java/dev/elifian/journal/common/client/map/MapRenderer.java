package dev.elifian.journal.common.client.map;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapOverlay;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.PixelArt;
import dev.elifian.journal.common.client.gui.RenderTargets;
import dev.elifian.journal.common.client.gui.TargetQuad;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.render.GpuQuads;
//$$ import dev.elifian.journal.common.client.render.JournalPipelines;
//$$ import dev.elifian.journal.common.client.render.TargetPass;
//$$ import net.minecraft.client.gui.navigation.ScreenRectangle;
//$$ import net.minecraft.client.gui.render.TextureSetup;
//$$ import net.minecraft.util.ARGB;
//#else
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.elifian.journal.common.client.gui.OffscreenPass;
import net.minecraft.client.renderer.GameRenderer;
//#endif

public final class MapRenderer {

    public static final int CHUNK_BLOCKS = SectionPos.SECTION_SIZE;
    static final int QUARTER_BLOCKS = 8;
    private static final int QUARTER_TEXELS = 8;
    static final int MAX_STEP = 32;
    /** Device pixels the tile target extends past the view on each side, so a pan this far reuses it. */
    private static final int PAN_SLACK = 64;
    /** Gui pixels two clearing positions may differ by and still count as the same. */
    private static final float SAME_POSITION = 1.0e-3f;

    private static final FloatArrayList clearingCircles = new FloatArrayList();
    private static final List<ResourceLocation> cutoutIcons = new ArrayList<>();
    private static final FloatArrayList cutoutShapes = new FloatArrayList();
    private static final MapOverlay.Clearings CLEARINGS = new MapOverlay.Clearings() {
        @Override
        public void around(float x, float y, float radius) {
            addClearing(x, y, radius * clearingZoom);
        }

        @Override
        public void rect(float x, float y, float width, float height, float degrees) {
            float along = Math.max(width, height);
            float across = Math.min(width, height);
            int circles = Mth.ceil(along / across);
            float step = along / circles;
            float radius = Mth.sqrt(step * step + across * across) / 2.0f;
            float radians = (width >= height ? degrees : degrees + 90.0f) * Mth.DEG_TO_RAD;
            float stepX = Mth.cos(radians) * step;
            float stepY = Mth.sin(radians) * step;
            for (int i = 0; i < circles; i++) {
                float offset = i - (circles - 1) / 2.0f;
                addClearing(x + stepX * offset, y + stepY * offset, radius);
            }
        }

        @Override
        public void cutout(ResourceLocation icon, float x, float y, float size, float outline) {
            cutoutIcons.add(icon);
            cutoutShapes.add(x);
            cutoutShapes.add(y);
            cutoutShapes.add(size);
            cutoutShapes.add(outline);
        }
    };

    private static final FloatArrayList fades = new FloatArrayList();
    private static short[] grid = new short[0];
    private static boolean[] heard = new boolean[0];
    private static float[] xs = new float[0];
    private static float[] zs = new float[0];
    private static int gridFirstChunkX;
    private static int gridFirstChunkZ;
    private static int gridStep = 1;
    private static int gridColumns;
    private static int gridRows;
    private static float clearingZoom = 1.0f;
    private static @Nullable RenderTarget cutoutMask;
    private static final Map<MapKind, DrawnTiles> drawnTiles = new EnumMap<>(MapKind.class);

    private MapRenderer() {
    }

    public static void render(GuiGraphics graphics, MapView view, int mouseX, int mouseY, float partialTick) {
//#if MC < 26.1
        graphics.flush();
//#endif
        double pixel = Minecraft.getInstance().getWindow().getGuiScale();
        long originX = Math.round(view.screenX(0.0) * pixel);
        long originY = Math.round(view.screenY(0.0) * pixel);
        MapOverlay.Clearings clearings = clearings((float) (view.scale() / view.targetScale()));
        for (MapOverlay overlay : JournalApi.overlays()) overlay.clearings(view, clearings);
        DrawnTiles drawn = drawnTiles.computeIfAbsent(view.kind(), kind -> new DrawnTiles());
        RenderTarget tiles = drawTiles(view, drawn, pixel, originX, originY);
        JournalGui.scissor(graphics, view.left(), view.top(), view.left() + view.width(), view.top() + view.height());
        composite(graphics, tiles, (float) ((drawn.left + originX - drawn.originX) / pixel), (float) ((drawn.top + originY - drawn.originY) / pixel), (float) (tiles.width / pixel), (float) (tiles.height / pixel));
        for (MapOverlay overlay : JournalApi.overlays()) overlay.renderGround(graphics, view, partialTick);
        Parchment.draw(graphics, view, grid, gridFirstChunkX, gridFirstChunkZ, gridStep, gridColumns, gridRows);
        if (!view.compact()) {
            BiomeHighlight.render(graphics, view);
            MapSearch.render(graphics, view);
        }
        for (MapOverlay overlay : JournalApi.overlays()) overlay.render(graphics, view, mouseX, mouseY, partialTick);
//#if MC < 26.1
        graphics.flush();
//#endif
        graphics.disableScissor();
    }

    static MapOverlay.Clearings clearings(float zoom) {
        clearingCircles.clear();
        cutoutIcons.clear();
        cutoutShapes.clear();
        clearingZoom = zoom;
        return CLEARINGS;
    }

    private static void addClearing(float x, float y, float radius) {
        if (clearingCircles.size() == TileTextures.MAX_CLEARINGS * 3) return;
        clearingCircles.add(x);
        clearingCircles.add(y);
        clearingCircles.add(radius);
    }

    static double nearestCrisp(double scale) {
        DoubleList levels = crispLevels();
        if (levels.isEmpty()) return Math.clamp(scale, MapSettings.minScale, MapSettings.maxScale);
        double nearest = levels.getDouble(0);
        for (int i = 1; i < levels.size(); i++) {
            if (Math.abs(Math.log(levels.getDouble(i) / scale)) < Math.abs(Math.log(nearest / scale))) {
                nearest = levels.getDouble(i);
            }
        }
        return nearest;
    }

    static double nextCrisp(double scale, int direction) {
        DoubleList levels = crispLevels();
        if (levels.isEmpty()) return Math.clamp(scale, MapSettings.minScale, MapSettings.maxScale);
        if (direction > 0) {
            for (int i = 0; i < levels.size(); i++) if (levels.getDouble(i) > scale) return levels.getDouble(i);
            return levels.getDouble(levels.size() - 1);
        }
        for (int i = levels.size() - 1; i >= 0; i--) if (levels.getDouble(i) < scale) return levels.getDouble(i);
        return levels.getDouble(0);
    }

    private static DoubleList crispLevels() {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        DoubleList levels = new DoubleArrayList();
        for (int step = MAX_STEP; step >= 1; step >>= 1) {
            double unit = QUARTER_TEXELS / (QUARTER_BLOCKS * step * gui);
            for (double texelPixels = 0.5; texelPixels * unit <= MapSettings.maxScale; texelPixels = texelPixels < 1.0 ? 1.0 : texelPixels + 1.0) {
                double scale = texelPixels * unit;
                int scaleStep = step(scale);
                if (scaleStep < step) break;
                if (scaleStep == step && scale >= MapSettings.minScale) levels.add(scale);
            }
        }
        return levels;
    }

    public static int step(double scale) {
        int step = 1;
        while (scale * CHUNK_BLOCKS * step < MapSettings.minChunkPixels && step < MAX_STEP) step <<= 1;
        return step;
    }

    static PictureGrid pictureGrid(int minX, int minZ, int maxX, int maxZ, int room, int maxTexelPixels) {
        int side = Math.max(maxX - minX, maxZ - minZ);
        int step = 1;
        while (Mth.positiveCeilDiv(side, step) > room && step < MAX_STEP) step <<= 1;
        int texelPixels = Math.clamp(room * step / side, 1, maxTexelPixels);
        int originX = Math.floorDiv(minX, step) * step;
        int originZ = Math.floorDiv(minZ, step) * step;
        return new PictureGrid(step, texelPixels, originX, originZ, Mth.positiveCeilDiv(maxX - originX, step) * texelPixels, Mth.positiveCeilDiv(maxZ - originZ, step) * texelPixels);
    }

    static double chunkCentreDistanceSqr(long chunk, double blockX, double blockZ) {
        double dx = ChunkPos.getX(chunk) * CHUNK_BLOCKS + CHUNK_BLOCKS / 2.0 - blockX;
        double dz = ChunkPos.getZ(chunk) * CHUNK_BLOCKS + CHUNK_BLOCKS / 2.0 - blockZ;
        return dx * dx + dz * dz;
    }

    public static List<Component> tooltip(MapView view, int mouseX, int mouseY) {
        if (!inside(view, mouseX, mouseY)) return List.of();
        List<Component> tooltip = List.of();
        for (MapOverlay overlay : JournalApi.overlays()) {
            List<Component> next = overlay.tooltip(view, mouseX, mouseY);
            if (!next.isEmpty()) tooltip = next;
        }
        return tooltip;
    }

    public static boolean mouseClicked(MapView view, double mouseX, double mouseY, int button) {
        if (!inside(view, mouseX, mouseY)) return false;
        List<MapOverlay> overlays = JournalApi.overlays();
        for (int i = overlays.size() - 1; i >= 0; i--) {
            if (overlays.get(i).mouseClicked(view, mouseX, mouseY, button)) return true;
        }
        return false;
    }

    private static boolean inside(MapView view, double mouseX, double mouseY) {
        return mouseX >= view.left() && mouseX < view.left() + view.width() && mouseY >= view.top() && mouseY < view.top() + view.height();
    }

    /** Draws the tiles around the view into the target of its map kind, or keeps it when nothing it shows changed and the view panned within {@link #PAN_SLACK}; {@code drawn} places it either way. */
    private static RenderTarget drawTiles(MapView view, DrawnTiles drawn, double pixel, long originX, long originY) {
        ClientMapCache.request(view.dimension(), chunk(view.worldX(view.left())), chunk(view.worldZ(view.top())), chunk(view.worldX(view.left() + view.width())), chunk(view.worldZ(view.top() + view.height())));
        fillGrid(view, step(view.scale()));
        int viewLeft = Mth.floor(view.left() * pixel);
        int viewTop = Mth.floor(view.top() * pixel);
        int viewRight = Mth.ceil((view.left() + view.width()) * pixel);
        int viewBottom = Mth.ceil((view.top() + view.height()) * pixel);
        TextureSet[] palette = ClientMapCache.palette(view.dimension());
        if (drawn.target != null && drawn.reusable(view, pixel, palette, originX, originY, viewLeft, viewTop, viewRight, viewBottom)) return drawn.target;
        int width = viewRight - viewLeft + 2 * PAN_SLACK;
        int height = viewBottom - viewTop + 2 * PAN_SLACK;
        int left = viewLeft - PAN_SLACK;
        int top = viewTop - PAN_SLACK;
        float projectionLeft = (float) (left / pixel + view.screenX(0.0) - originX / pixel);
        float projectionTop = (float) (top / pixel + view.screenY(0.0) - originY / pixel);
        RenderTarget tiles = drawn.target = redraw(drawn.target, width, height, projectionLeft, projectionLeft + (float) (width / pixel), projectionTop + (float) (height / pixel), projectionTop, () -> emitGrid(view));
        drawn.record(view, pixel, palette, originX, originY, left, top, width, height);
        return tiles;
    }

    static void emitTiles(MapProjection view, int step) {
        fillGrid(view, step);
        emitGrid(view);
    }

    private static void fillGrid(MapProjection view, int step) {
        int minChunkX = chunk(view.worldX(view.left()));
        int maxChunkX = chunk(view.worldX(view.left() + view.width()));
        int minChunkZ = chunk(view.worldZ(view.top()));
        int maxChunkZ = chunk(view.worldZ(view.top() + view.height()));
        int firstChunkX = Math.floorDiv(minChunkX, step) * step;
        int firstChunkZ = Math.floorDiv(minChunkZ, step) * step;
        int columns = (Math.floorDiv(maxChunkX, step) * step - firstChunkX) / step + 1;
        int rows = (Math.floorDiv(maxChunkZ, step) * step - firstChunkZ) / step + 1;
        int cells = (columns + 2) * (rows + 2);
        if (grid.length < cells) {
            grid = new short[cells];
            heard = new boolean[cells];
        }
        ClientMapCache.fill(view.dimension(), grid, heard, firstChunkX, firstChunkZ, step, columns, rows);
        gridFirstChunkX = firstChunkX;
        gridFirstChunkZ = firstChunkZ;
        gridStep = step;
        gridColumns = columns;
        gridRows = rows;
    }

    private static void emitGrid(MapProjection view) {
        if (xs.length < gridColumns * 2 + 1) xs = new float[gridColumns * 2 + 1];
        if (zs.length < gridRows * 2 + 1) zs = new float[gridRows * 2 + 1];
        double quarterBlocks = (double) QUARTER_BLOCKS * gridStep;
        for (int i = 0; i <= gridColumns * 2; i++) {
            xs[i] = (float) view.screenX(gridFirstChunkX * (double) CHUNK_BLOCKS + i * quarterBlocks);
        }
        for (int i = 0; i <= gridRows * 2; i++) {
            zs[i] = (float) view.screenY(gridFirstChunkZ * (double) CHUNK_BLOCKS + i * quarterBlocks);
        }
        Autotile.emit(grid, gridColumns, gridRows, ClientMapCache.palette(view.dimension()), view.dimension(), ClientMapCache.paletteIds(view.dimension()), gridFirstChunkX, gridFirstChunkZ, gridStep, xs, zs);
        if (MapSettings.hearsayFade > 0.0f) collectFades(gridColumns, gridRows);
    }

    private static int chunk(double block) {
        return Mth.floor(block / CHUNK_BLOCKS);
    }

    private static void collectFades(int columns, int rows) {
        int stride = columns + 2;
        for (int row = 0; row < rows; row++) {
            int start = -1;
            for (int column = 0; column <= columns; column++) {
                int index = (row + 1) * stride + column + 1;
                boolean faded = column < columns && heard[index] && grid[index] != 0;
                if (faded && start < 0) start = column;
                if (faded || start < 0) continue;
                fades.add(xs[start * 2]);
                fades.add(zs[row * 2]);
                fades.add(xs[column * 2]);
                fades.add(zs[row * 2 + 2]);
                start = -1;
            }
        }
    }

    /** A tile target and what it holds: the inputs it was drawn from and where it sat in device pixels. */
    private static final class DrawnTiles {

        private @Nullable RenderTarget target;
        private @Nullable ResourceKey<Level> dimension;
        private double scale;
        private double pixel;
        private TextureSet @Nullable [] palette;
        private float fade;
        private long[] tints = new long[0];
        private double screenX;
        private double screenY;
        private long originX;
        private long originY;
        private int left;
        private int top;
        private int width;
        private int height;
        private int firstChunkX;
        private int firstChunkZ;
        private int step;
        private int columns;
        private int rows;
        private short[] grid = new short[0];
        private boolean[] heard = new boolean[0];
        private final FloatArrayList circles = new FloatArrayList();
        private final List<ResourceLocation> cutoutIcons = new ArrayList<>();
        private final FloatArrayList cutoutShapes = new FloatArrayList();

        boolean reusable(MapView view, double pixel, TextureSet[] palette, long originX, long originY, int viewLeft, int viewTop, int viewRight, int viewBottom) {
            if (view.dimension() != dimension || view.scale() != scale || pixel != this.pixel || palette != this.palette || MapSettings.hearsayFade != fade || !TileTints.same(tints)) return false;
            long shiftedLeft = left + originX - this.originX;
            long shiftedTop = top + originY - this.originY;
            if (shiftedLeft > viewLeft || shiftedTop > viewTop || shiftedLeft + width < viewRight || shiftedTop + height < viewBottom) return false;
            if (gridFirstChunkX != firstChunkX || gridFirstChunkZ != firstChunkZ || gridStep != step || gridColumns != columns || gridRows != rows) return false;
            int cells = (columns + 2) * (rows + 2);
            if (!Arrays.equals(MapRenderer.grid, 0, cells, grid, 0, cells) || !Arrays.equals(MapRenderer.heard, 0, cells, heard, 0, cells)) return false;
            float panX = (float) (view.screenX(0.0) - screenX);
            float panY = (float) (view.screenY(0.0) - screenY);
            return MapRenderer.cutoutIcons.equals(cutoutIcons) && panned(clearingCircles, circles, 3, panX, panY) && panned(MapRenderer.cutoutShapes, cutoutShapes, 4, panX, panY);
        }

        void record(MapView view, double pixel, TextureSet[] palette, long originX, long originY, int left, int top, int width, int height) {
            dimension = view.dimension();
            scale = view.scale();
            this.pixel = pixel;
            this.palette = palette;
            fade = MapSettings.hearsayFade;
            tints = TileTints.stamps();
            screenX = view.screenX(0.0);
            screenY = view.screenY(0.0);
            this.originX = originX;
            this.originY = originY;
            this.left = left;
            this.top = top;
            this.width = width;
            this.height = height;
            firstChunkX = gridFirstChunkX;
            firstChunkZ = gridFirstChunkZ;
            step = gridStep;
            columns = gridColumns;
            rows = gridRows;
            int cells = (columns + 2) * (rows + 2);
            if (grid.length < cells) {
                grid = new short[cells];
                heard = new boolean[cells];
            }
            System.arraycopy(MapRenderer.grid, 0, grid, 0, cells);
            System.arraycopy(MapRenderer.heard, 0, heard, 0, cells);
            circles.clear();
            circles.addAll(clearingCircles);
            cutoutIcons.clear();
            cutoutIcons.addAll(MapRenderer.cutoutIcons);
            cutoutShapes.clear();
            cutoutShapes.addAll(MapRenderer.cutoutShapes);
        }

        /**
         * Whether {@code current} holds the {@code recorded} shapes moved by the pan; each shape starts with its x and y. Shapes are float screen
         * positions, so a shape far off screen moves in steps of its float spacing; the tolerance adds that rounding to {@link #SAME_POSITION}.
         */
        private static boolean panned(FloatArrayList current, FloatArrayList recorded, int stride, float panX, float panY) {
            if (current.size() != recorded.size()) return false;
            float[] now = current.elements();
            float[] then = recorded.elements();
            for (int i = 0; i < current.size(); i++) {
                int field = i % stride;
                float pan = field == 0 ? panX : field == 1 ? panY : 0.0f;
                if (Math.abs(now[i] - then[i] - pan) > SAME_POSITION + Math.ulp(now[i]) + Math.ulp(then[i]) + Math.ulp(pan)) return false;
            }
            return true;
        }
    }

    record PictureGrid(int step, int texelPixels, int originX, int originZ, int contentWidth, int contentHeight) {
    }

//#if MC >= 26.1
    //$$ private static RenderTarget prepared(@Nullable RenderTarget existing, int width, int height) {
        //$$ RenderTarget prepared = RenderTargets.sized(existing, width, height, false);
        //$$ TargetPass.clear(prepared);
        //$$ return prepared;
    //$$ }
//$$
    //$$ private static RenderTarget redraw(@Nullable RenderTarget existing, int width, int height, float left, float right, float bottom, float top, Runnable emit) {
        //$$ RenderTarget tiles = prepared(existing, width, height);
        //$$ drawTiles(tiles, new ScreenRectangle(0, 0, width, height), left, right, bottom, top, emit);
        //$$ return tiles;
    //$$ }
//$$
    //$$ static void drawTiles(RenderTarget tiles, ScreenRectangle clip, float left, float right, float bottom, float top, Runnable emit) {
        //$$ RenderTarget mask = cutoutMask = prepared(cutoutMask, tiles.width, tiles.height);
        //$$ drawCutouts(new TargetPass(mask, clip, left, right, bottom, top), new Matrix4f().setOrtho(left, right, bottom, top, -1.0f, 1.0f));
        //$$ emit.run();
        //$$ TargetPass pass = new TargetPass(tiles, clip, left, right, bottom, top);
        //$$ TileTextures.draw(pass, mask, clearingCircles);
        //$$ drawFades(pass);
    //$$ }
//$$
    //$$ private static void drawFades(TargetPass pass) {
        //$$ if (fades.isEmpty()) return;
        //$$ GpuQuads quads = new GpuQuads(JournalPipelines.FADE, TextureSetup.noTexture());
        //$$ float[] values = fades.elements();
        //$$ int color = ARGB.colorFromFloat(MapSettings.hearsayFade, 0.0f, 0.0f, 0.0f);
        //$$ for (int i = 0; i < fades.size(); i += 4) quads.quad(values[i], values[i + 1], values[i + 2], values[i + 3], 0.0f, 0.0f, 0.0f, 0.0f, color);
        //$$ pass.draw(quads);
        //$$ fades.clear();
    //$$ }
//$$
    //$$ private static void drawCutouts(TargetPass pass, Matrix4f clip) {
        //$$ float[] shapes = cutoutShapes.elements();
        //$$ for (int i = 0; i < cutoutIcons.size(); i++) {
            //$$ float x = shapes[i * 4];
            //$$ float y = shapes[i * 4 + 1];
            //$$ float size = shapes[i * 4 + 2];
            //$$ float outline = shapes[i * 4 + 3];
            //$$ if (!clip.testAab(x - outline, y - outline, 0.0f, x + size + outline, y + size + outline, 0.0f)) continue;
            //$$ PixelArt art = PixelArt.begin(cutoutIcons.get(i), 1, 1);
            //$$ for (int dx = -1; dx <= 1; dx++) {
                //$$ for (int dy = -1; dy <= 1; dy++) {
                    //$$ art.quad(x + dx * outline, y + dy * outline, size, size, 0.0f, 0.0f, 1.0f, 1.0f);
                //$$ }
            //$$ }
            //$$ art.end(pass);
        //$$ }
    //$$ }
//$$
    //$$ private static void composite(GuiGraphics graphics, RenderTarget tiles, float x, float y, float width, float height) {
        //$$ TargetQuad.blit(graphics, JournalPipelines.TARGET_BLIT_PREMULTIPLIED, tiles, JournalPipelines.nearest(), x, y, width, height, -1);
    //$$ }
//#else
    private static RenderTarget redraw(@Nullable RenderTarget existing, int width, int height, float left, float right, float bottom, float top, Runnable emit) {
        OffscreenPass pass = new OffscreenPass();
        RenderTarget tiles = prepared(existing, width, height);
        OffscreenPass.project(left, right, bottom, top);
        drawTiles(tiles, emit);
        pass.end();
        return tiles;
    }

    private static RenderTarget prepared(@Nullable RenderTarget existing, int width, int height) {
        RenderTarget prepared = RenderTargets.sized(existing, width, height, false, GlConst.GL_NEAREST);
        prepared.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        prepared.clear(Minecraft.ON_OSX);
        return prepared;
    }

    /** Draws inside an {@link OffscreenPass} whose projection places the tiles; leaves {@code tiles} bound. */
    static void drawTiles(RenderTarget tiles, Runnable emit) {
        RenderTarget mask = cutoutMask = prepared(cutoutMask, tiles.width, tiles.height);
        Matrix4f pose = new Matrix4f();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        mask.bindWrite(true);
        drawCutouts(pose);
        tiles.bindWrite(true);
        emit.run();
        RenderSystem.blendFuncSeparate(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
        TileTextures.draw(pose, mask.getColorTextureId(), clearingCircles);
        drawFades(pose);
        RenderSystem.defaultBlendFunc();
    }

    private static void drawFades(Matrix4f pose) {
        if (fades.isEmpty()) return;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.blendFunc(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_ALPHA);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] values = fades.elements();
        float alpha = MapSettings.hearsayFade;
        for (int i = 0; i < fades.size(); i += 4) {
            buffer.addVertex(pose, values[i], values[i + 1], 0.0f).setColor(0.0f, 0.0f, 0.0f, alpha);
            buffer.addVertex(pose, values[i], values[i + 3], 0.0f).setColor(0.0f, 0.0f, 0.0f, alpha);
            buffer.addVertex(pose, values[i + 2], values[i + 3], 0.0f).setColor(0.0f, 0.0f, 0.0f, alpha);
            buffer.addVertex(pose, values[i + 2], values[i + 1], 0.0f).setColor(0.0f, 0.0f, 0.0f, alpha);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        fades.clear();
    }

    /** Skips icons whose outlined box misses the target: the pass projection is the whole clip transform, so they would raster nothing. */
    private static void drawCutouts(Matrix4f pose) {
        Matrix4f clip = RenderSystem.getProjectionMatrix();
        float[] shapes = cutoutShapes.elements();
        for (int i = 0; i < cutoutIcons.size(); i++) {
            float x = shapes[i * 4];
            float y = shapes[i * 4 + 1];
            float size = shapes[i * 4 + 2];
            float outline = shapes[i * 4 + 3];
            if (!clip.testAab(x - outline, y - outline, 0.0f, x + size + outline, y + size + outline, 0.0f)) continue;
            PixelArt art = PixelArt.begin(pose, cutoutIcons.get(i), 1, 1);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    art.quad(x + dx * outline, y + dy * outline, size, size, 0.0f, 0.0f, 1.0f, 1.0f);
                }
            }
            art.end();
        }
    }

    private static void composite(GuiGraphics graphics, RenderTarget tiles, float x, float y, float width, float height) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
        TargetQuad.blit(graphics.pose().last().pose(), tiles, x, y, width, height);
        RenderSystem.defaultBlendFunc();
    }
//#endif
}
