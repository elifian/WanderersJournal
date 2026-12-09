package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public record NineSlice(ResourceLocation texture, int size, int border, int scale, Fill fill) {

    public enum Fill {
        STRETCH,
        TILE
    }

    public static NineSlice of(String path, int size, int border, int scale, Fill fill) {
        return new NineSlice(WanderersJournal.id("textures/gui/journal/" + path + ".png"), size, border, scale, fill);
    }

    public static NineSlice art(String path, int size, int border, Fill fill) {
        return of(path, size, border, JournalSprites.ART_SCALE, fill);
    }

    public static NineSlice ui(String path) {
        return art(path, 12, 4, Fill.STRETCH);
    }

    public int borderWidth() {
        return border / scale;
    }

    public void draw(GuiGraphics graphics, Area area) {
        draw(graphics, area.x(), area.y(), area.width(), area.height());
    }

    public void draw(GuiGraphics graphics, int x, int y, int width, int height) {
        draw(graphics, x, y, width, height, 1.0f);
    }

    public void draw(GuiGraphics graphics, float x, float y, float width, float height, float zoom) {
        double pixel = Minecraft.getInstance().getWindow().getGuiScale();
        float edge = border * zoom / scale;
        float left = JournalLayout.snap(x, pixel);
        float top = JournalLayout.snap(y, pixel);
        float right = JournalLayout.snap(x + width, pixel);
        float bottom = JournalLayout.snap(y + height, pixel);
        float innerLeft = JournalLayout.snap(x + edge, pixel);
        float innerTop = JournalLayout.snap(y + edge, pixel);
        float innerRight = JournalLayout.snap(x + width - edge, pixel);
        float innerBottom = JournalLayout.snap(y + height - edge, pixel);
        int centre = size - 2 * border;
        int far = size - border;
        PixelArt art = PixelArt.begin(graphics, texture, size, size);
        art.quad(left, top, innerLeft - left, innerTop - top, 0, 0, border, border);
        art.quad(innerRight, top, right - innerRight, innerTop - top, far, 0, border, border);
        art.quad(left, innerBottom, innerLeft - left, bottom - innerBottom, 0, far, border, border);
        art.quad(innerRight, innerBottom, right - innerRight, bottom - innerBottom, far, far, border, border);
        fill(art, innerLeft, top, innerRight - innerLeft, innerTop - top, border, 0, centre, border, zoom, pixel);
        fill(art, innerLeft, innerBottom, innerRight - innerLeft, bottom - innerBottom, border, far, centre, border, zoom, pixel);
        fill(art, left, innerTop, innerLeft - left, innerBottom - innerTop, 0, border, border, centre, zoom, pixel);
        fill(art, innerRight, innerTop, right - innerRight, innerBottom - innerTop, far, border, border, centre, zoom, pixel);
        if (!JournalSprites.mask(texture).empty(border, border, centre, centre)) {
            fill(art, innerLeft, innerTop, innerRight - innerLeft, innerBottom - innerTop, border, border, centre, centre, zoom, pixel);
        }
        art.end();
    }

    private void fill(PixelArt art, float x, float y, float width, float height, int u, int v, int regionWidth, int regionHeight, float zoom, double pixel) {
        if (fill == Fill.STRETCH) {
            art.quad(x, y, width, height, u, v, regionWidth, regionHeight);
            return;
        }
        float tileWidth = regionWidth * zoom / scale;
        float tileHeight = regionHeight * zoom / scale;
        for (int row = 0; row * tileHeight < height; row++) {
            float y0 = JournalLayout.snap(y + row * tileHeight, pixel);
            float y1 = JournalLayout.snap(y + Math.min((row + 1) * tileHeight, height), pixel);
            for (int column = 0; column * tileWidth < width; column++) {
                float x0 = JournalLayout.snap(x + column * tileWidth, pixel);
                float x1 = JournalLayout.snap(x + Math.min((column + 1) * tileWidth, width), pixel);
                art.quad(x0, y0, x1 - x0, y1 - y0, u, v, (x1 - x0) / tileWidth * regionWidth, (y1 - y0) / tileHeight * regionHeight);
            }
        }
    }
}
