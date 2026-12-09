package dev.elifian.journal.common.client.hud;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.gui.NineSlice.Fill;
import dev.elifian.journal.common.client.gui.PixelArt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class MinimapEditorFrame {

    private static final int SCALE = 4;
    private static final NineSlice HOVER = NineSlice.of("hud/editor_frame", 32, 8, SCALE, Fill.STRETCH);
    private static final NineSlice DRAG = NineSlice.of("hud/editor_frame_drag", 32, 8, SCALE, Fill.STRETCH);
    private static final ResourceLocation GUIDE_VERTICAL = texture("editor_guide_vertical");
    private static final ResourceLocation GUIDE_HORIZONTAL = texture("editor_guide_horizontal");
    private static final ResourceLocation TICK_VERTICAL = texture("editor_tick_vertical");
    private static final ResourceLocation TICK_HORIZONTAL = texture("editor_tick_horizontal");
    private static final int GUIDE_THICKNESS = 4;
    private static final int GUIDE_PERIOD = 16;
    private static final int TICK_LENGTH = 20;
    private static final int TICK_CENTER = 9;
    private static final int NO_GUIDE = -1;

    private MinimapEditorFrame() {
    }

    static void draw(GuiGraphics graphics, int left, int top, int width, int height, boolean dragging, int guideX, int guideY) {
        (dragging ? DRAG : HOVER).draw(graphics, left, top, width, height);
        if (!dragging) return;
        if (guideX != NO_GUIDE) verticalGuide(graphics, Math.min(guideX, graphics.guiWidth() - 1), top, height);
        if (guideY != NO_GUIDE) horizontalGuide(graphics, Math.min(guideY, graphics.guiHeight() - 1), left, width);
    }

    private static void verticalGuide(GuiGraphics graphics, int x, int top, int height) {
        float thickness = GUIDE_THICKNESS / (float) SCALE;
        float period = GUIDE_PERIOD / (float) SCALE;
        PixelArt guide = PixelArt.begin(graphics, GUIDE_VERTICAL, GUIDE_THICKNESS, GUIDE_PERIOD);
        for (float y = 0.0f; y < graphics.guiHeight(); y += period) {
            guide.quad(x, y, thickness, period, 0.0f, 0.0f, GUIDE_THICKNESS, GUIDE_PERIOD);
        }
        guide.end();
        float tickLeft = x - TICK_CENTER / (float) SCALE;
        float tickLength = TICK_LENGTH / (float) SCALE;
        PixelArt.begin(graphics, TICK_HORIZONTAL, TICK_LENGTH, GUIDE_THICKNESS)
                .quad(tickLeft, top, tickLength, thickness, 0.0f, 0.0f, TICK_LENGTH, GUIDE_THICKNESS)
                .quad(tickLeft, top + height - 1.0f / SCALE, tickLength, thickness, 0.0f, 0.0f, TICK_LENGTH, GUIDE_THICKNESS)
                .end();
    }

    private static void horizontalGuide(GuiGraphics graphics, int y, int left, int width) {
        float thickness = GUIDE_THICKNESS / (float) SCALE;
        float period = GUIDE_PERIOD / (float) SCALE;
        PixelArt guide = PixelArt.begin(graphics, GUIDE_HORIZONTAL, GUIDE_PERIOD, GUIDE_THICKNESS);
        for (float x = 0.0f; x < graphics.guiWidth(); x += period) {
            guide.quad(x, y, period, thickness, 0.0f, 0.0f, GUIDE_PERIOD, GUIDE_THICKNESS);
        }
        guide.end();
        float tickTop = y - TICK_CENTER / (float) SCALE;
        float tickLength = TICK_LENGTH / (float) SCALE;
        PixelArt.begin(graphics, TICK_VERTICAL, GUIDE_THICKNESS, TICK_LENGTH)
                .quad(left, tickTop, thickness, tickLength, 0.0f, 0.0f, GUIDE_THICKNESS, TICK_LENGTH)
                .quad(left + width - 1.0f / SCALE, tickTop, thickness, tickLength, 0.0f, 0.0f, GUIDE_THICKNESS, TICK_LENGTH)
                .end();
    }

    private static ResourceLocation texture(String name) {
        return WanderersJournal.id("textures/gui/journal/hud/" + name + ".png");
    }
}
