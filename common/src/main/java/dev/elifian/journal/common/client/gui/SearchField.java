package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.marker.MarkerArt;
import dev.elifian.journal.common.platform.Services;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
//#if MC >= 26.1
//$$ import net.minecraft.client.input.CharacterEvent;
//#endif

public final class SearchField {

    public static final int HEIGHT = 14;
    private static final int MAX_LENGTH = 32;

    private final Component hint;
    private final JournalControls controls;
    private final EditBox box;

    public SearchField(Component hint) {
        this(hint, JournalGui.controls(), JournalScreen::firstSpread);
    }

    public SearchField(Component hint, JournalControls controls, Runnable changed) {
        this.hint = hint;
        this.controls = controls;
        box = inkBox(JournalFonts.font(), HEIGHT - 2, hint, value -> changed.run());
    }

    static EditBox inkBox(Font font, int height, Component hint, Consumer<String> responder) {
        EditBox box = new EditBox(font, 0, 0, 0, height, hint);
        box.setBordered(false);
        box.setMaxLength(MAX_LENGTH);
        box.setTextColor(JournalPalette.INK);
        Services.PLATFORM.setTextShadow(box, false);
        box.setResponder(responder);
        return box;
    }

    public String value() {
        return box.getValue();
    }

    public void clear() {
        box.setValue("");
    }

    public boolean focused() {
        return box.isFocused();
    }

    public void focus() {
        controls.focus(box);
    }

    public void unfocus() {
        box.setFocused(false);
    }

    public boolean render(GuiGraphics graphics, Area area, int mouseX, int mouseY, float partialTick) {
        int fieldWidth = area.width() - JournalSprites.ICON_SIZE;
        box.setPosition(area.x() + 1, area.y() + 3);
        box.setWidth(fieldWidth - 2);
        MarkerArt.underline(graphics, area.x(), area.bottom() - 1, fieldWidth, false);
        JournalSprites.centeredIcon(graphics, JournalSprites.SEARCH, new Area(area.x() + fieldWidth, area.y() - 1, JournalSprites.ICON_SIZE, JournalSprites.ICON_SIZE));
        if (box.getValue().isEmpty() && !box.isFocused()) {
            graphics.drawString(JournalFonts.font(), hint, area.x() + 1, area.y() + 3, JournalPalette.INK_FADED, false);
        }
        boolean hovered = controls.field(graphics, area, box);
//#if MC >= 26.4
        //$$ box.extractRenderState(graphics);
//#else
        box.render(graphics, mouseX, mouseY, partialTick);
//#endif
        return hovered;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
//#if MC >= 26.1
        //$$ return box.isFocused() && box.mouseClicked(WidgetClicks.at(mouseX, mouseY, button), false);
//#else
        return box.isFocused() && box.mouseClicked(mouseX, mouseY, button);
//#endif
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!box.isFocused()) return false;
        if (keyCode == InputConstants.KEY_ESCAPE) box.setFocused(false);
        else box.keyPressed(keyCode, scanCode, modifiers);
        return true;
    }

    public boolean charTyped(char codePoint, int modifiers) {
        return box.isFocused() && box.charTyped(codePoint, modifiers);
    }
}
