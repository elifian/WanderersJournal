package dev.elifian.journal.common.client.hud;

import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.gui.NineSlice.Fill;
import net.minecraft.client.gui.GuiGraphics;

final class MinimapFrame {

    static final int MAP_INSET = 1;
    static final int OUTSET = 6;

    private static final int SCALE = 4;
    private static final NineSlice PAPER = NineSlice.of("hud/minimap_paper", 64, 16, SCALE, Fill.TILE);
    private static final NineSlice RING = NineSlice.of("hud/minimap_frame", 128, 32, SCALE, Fill.TILE);
    private static final NineSlice LABEL = NineSlice.of("hud/biome_label", 128, 32, SCALE, Fill.TILE);

    private MinimapFrame() {
    }

    static void page(GuiGraphics graphics, int left, int top, int width, int height) {
        PAPER.draw(graphics, left, top, width, height);
    }

    static void ring(GuiGraphics graphics, int left, int top, int width, int height) {
        RING.draw(graphics, left - OUTSET, top - OUTSET, width + 2 * OUTSET, height + 2 * OUTSET);
    }

    static void label(GuiGraphics graphics, float left, float top, float width, float height, float zoom, int alpha) {
        float outset = OUTSET * zoom;
        JournalSprites.shade(graphics, 1.0f, 1.0f, 1.0f, alpha / 255.0f);
        LABEL.draw(graphics, left - outset, top - outset, width + 2 * outset, height + 2 * outset, zoom);
        JournalSprites.unshade(graphics);
    }
}
