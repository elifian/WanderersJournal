package dev.elifian.journal.common.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public record ButtonStyle(float hoverLift, float hoverRiseSeconds, float hoverFallSeconds, float pressSquish, float pressSeconds, float tabPullSeconds) {

    public static final NineSlice HOVER_FRAME = NineSlice.ui("frames/hover");
    public static final NineSlice SELECTED_FRAME = NineSlice.ui("frames/selected");
    public static final NineSlice TOOL_PANEL = NineSlice.art("frames/toolbar", 6, 2, NineSlice.Fill.STRETCH);
    public static final int TOOLBAR_GAP = 1;
    public static final int MAP_TOOL_GAP = 3;
    public static final int MAP_TOOL_MARGIN = 2;
    public static final ButtonStyle STILL = new ButtonStyle(0.0f, 1.0f, 1.0f, 0.0f, 1.0f, 1.0f);

    private static final Tween.Ease LIFT_EASE = Tween.Ease.backOut(2.2f);
    private static final float SQUISH_SPREAD = 0.5f;

    public static void drawFrame(GuiGraphics graphics, Area area, boolean selected, boolean hovered) {
        if (selected) SELECTED_FRAME.draw(graphics, area);
        else if (hovered) HOVER_FRAME.draw(graphics, area);
    }

    float lift(float level) {
        return level == 0.0f ? 1.0f : 1.0f + hoverLift * LIFT_EASE.apply(level);
    }

    float squish(float progress) {
        return progress >= 1.0f ? 0.0f : Mth.sin(progress * Mth.PI) * pressSquish;
    }

    static float widen(float squish) {
        return 1.0f + squish * SQUISH_SPREAD;
    }
}
