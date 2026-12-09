package dev.elifian.journal.common.client.gui;

import net.minecraft.client.gui.GuiGraphics;

public record JournalButton(Area area, boolean enabled, boolean hovered, boolean selected, float scaleX, float scaleY) {

    public ButtonState state() {
        return ButtonState.of(enabled, hovered);
    }

    public JournalButton at(Area art) {
        return new JournalButton(art, enabled, hovered, selected, scaleX, scaleY);
    }

    public void draw(GuiGraphics graphics, Art art) {
        if (scaleX == 1.0f && scaleY == 1.0f) {
            art.draw(graphics, this);
            return;
        }
        float centerX = area.x() + area.width() / 2.0f;
        float centerY = area.y() + area.height() / 2.0f;
        graphics.pose().pushPose();
        JournalGui.translate(graphics, centerX, centerY);
        JournalGui.scale(graphics, scaleX, scaleY);
        JournalGui.translate(graphics, -centerX, -centerY);
        art.draw(graphics, this);
        graphics.pose().popPose();
    }

    public void drawFrame(GuiGraphics graphics) {
        ButtonStyle.drawFrame(graphics, area, selected, hovered && enabled);
    }

    public void drawSelectedFrame(GuiGraphics graphics) {
        if (selected) ButtonStyle.SELECTED_FRAME.draw(graphics, area);
    }

    @FunctionalInterface
    public interface Art {

        void draw(GuiGraphics graphics, JournalButton button);
    }
}
