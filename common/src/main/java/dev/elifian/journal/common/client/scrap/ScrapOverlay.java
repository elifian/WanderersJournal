package dev.elifian.journal.common.client.scrap;

import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapOverlay;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.gui.JournalLayout;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.gui.PixelArt;
import dev.elifian.journal.common.client.map.MapRenderer;
import dev.elifian.journal.common.scrap.TornPatch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class ScrapOverlay implements MapOverlay {

    private static final NineSlice TORN = NineSlice.art("scrap/torn", 40, 8, NineSlice.Fill.TILE);
    private static final int MIN_EDGED_CELL_PIXELS = 3;

    @Override
    public void render(GuiGraphics graphics, MapProjection projection, int mouseX, int mouseY, float partialTick) {
        if (projection.kind() == MapKind.SCRAP || ClientScraps.torn().isEmpty()) return;
        JournalSprites.shade(graphics, 1.0f, 1.0f, 1.0f, ScrapClientSettings.tornOpacity);
        PixelArt art = PixelArt.begin(graphics, TORN.texture(), TORN.size(), TORN.size());
        for (TornPatch patch : ClientScraps.torn()) {
            if (patch.dimension().equals(projection.dimension())) draw(art, projection, patch);
        }
        art.end();
        JournalSprites.unshade(graphics);
    }

    private static void draw(PixelArt art, MapProjection projection, TornPatch patch) {
        double pixel = Minecraft.getInstance().getWindow().getGuiScale();
        int step = MapRenderer.step(projection.scale());
        int minColumn = Math.floorDiv(patch.chunkX() + step - 1, step);
        int minRow = Math.floorDiv(patch.chunkZ() + step - 1, step);
        int maxColumn = Math.floorDiv(patch.chunkX() + patch.columns() - 1, step);
        int maxRow = Math.floorDiv(patch.chunkZ() + patch.rows() - 1, step);
        float cell = (float) (MapRenderer.CHUNK_BLOCKS * step * projection.scale());
        float originX = (float) (Math.floor(projection.screenXNearest(minColumn * step * MapRenderer.CHUNK_BLOCKS) * pixel) / pixel);
        float originY = (float) (Math.floor(projection.screenYNearest(minRow * step * MapRenderer.CHUNK_BLOCKS) * pixel) / pixel);
        int firstColumn = Math.max(0, Mth.floor((projection.left() - originX) / cell));
        int lastColumn = Math.min(maxColumn - minColumn, Mth.floor((projection.left() + projection.width() - originX) / cell));
        int firstRow = Math.max(0, Mth.floor((projection.top() - originY) / cell));
        int lastRow = Math.min(maxRow - minRow, Mth.floor((projection.top() + projection.height() - originY) / cell));
        boolean detailed = cell * pixel >= MIN_EDGED_CELL_PIXELS;
        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                int chunkX = (minColumn + column) * step;
                int chunkZ = (minRow + row) * step;
                if (!patch.torn(chunkX, chunkZ)) continue;
                float x = originX + column * cell;
                float y = originY + row * cell;
                if (detailed) {
                    drawCell(art, patch, chunkX, chunkZ, step, x, y, cell, pixel);
                } else {
                    art.quad(x, y, cell, cell, TORN.border(), TORN.border(), TORN.size() - 2 * TORN.border(), TORN.size() - 2 * TORN.border());
                }
            }
        }
    }

    private static void drawCell(PixelArt art, TornPatch patch, int chunkX, int chunkZ, int step, float x, float y, float cell, double pixel) {
        int border = TORN.border();
        int far = TORN.size() - border;
        float edge = JournalLayout.wholePixels((double) cell * border / TORN.size(), pixel);
        int west = patch.torn(chunkX - step, chunkZ) ? border : 0;
        int east = patch.torn(chunkX + step, chunkZ) ? far - border : far;
        int north = patch.torn(chunkX, chunkZ - step) ? border : 0;
        int south = patch.torn(chunkX, chunkZ + step) ? far - border : far;
        drawRow(art, x, y, edge, cell, edge, west, east, north, border);
        drawRow(art, x, y + edge, edge, cell, cell - 2.0f * edge, west, east, border, far - border);
        drawRow(art, x, y + cell - edge, edge, cell, edge, west, east, south, border);
    }

    private static void drawRow(PixelArt art, float x, float y, float edge, float cell, float height, int west, int east, int v, int regionHeight) {
        int border = TORN.border();
        art.quad(x, y, edge, height, west, v, border, regionHeight);
        art.quad(x + edge, y, cell - 2.0f * edge, height, border, v, TORN.size() - 2 * border, regionHeight);
        art.quad(x + cell - edge, y, edge, height, east, v, border, regionHeight);
    }
}
