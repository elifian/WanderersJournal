package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.hotkey.Hotkeys;
import dev.elifian.journal.common.client.map.MapSearch;
import dev.elifian.journal.common.client.marker.MarkerArt;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.stream.Stream;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.client.input.CharacterEvent;
//#else
import org.lwjgl.glfw.GLFW;
//#endif

final class MapSearchBar {

    private static final int MIN_FIELD_WIDTH = 96;
    private static final int FIELD_HEIGHT = 12;
    private static final int PADDING = 2;
    private static final int INSET = 3;
    private static final float SLIDE_SECONDS = 0.15f;

    private final IntConsumer jump;
    private final ButtonLayout.Button button;
    private final List<Component> help = Stream.of("name", "mod", "tag", "exclude", "either").<Component>map(term -> WanderersJournal.text("map.search_help." + term)).toList();
    private final Component hint = WanderersJournal.text("map.search.hint");
    private final Tween slide = new Tween();
    private @Nullable EditBox field;
    private boolean open;
    private boolean focusPending;
    private Area area = Area.EMPTY;

    MapSearchBar(IntConsumer jump, JournalButton.Art icon) {
        this.jump = jump;
        Component label = WanderersJournal.text("map.search");
        button = ButtonLayout.button(JournalSprites.ICON_SIZE, icon, () -> label, this::toggle).hotkey(Hotkeys.SEARCH);
    }

    Area area() {
        return area;
    }

    void focus() {
        if (!open) expand();
        focusPending = true;
    }

    void clear() {
        focusPending = false;
        if (field != null) {
            field.setFocused(false);
            field.setValue("");
        }
        MapSearch.clear();
        if (open) {
            open = false;
            slide.start(SLIDE_SECONDS);
        }
    }

    List<Component> render(GuiGraphics graphics, int left, int top, int mouseX, int mouseY, float partialTick) {
        if (!MapSearch.available()) {
            if (field != null) clear();
            field = null;
            slide.stop();
            area = Area.EMPTY;
            return List.of();
        }
        JournalControls controls = JournalGui.controls();
        Font font = JournalFonts.font();
        if (field == null) field = SearchField.inkBox(font, font.lineHeight, hint, MapSearch::search);
        if (focusPending) {
            focusPending = false;
            controls.focus(field);
        }
        if (open && !field.isFocused() && field.getValue().isEmpty() && !slide.running()) clear();
        Component buttonTooltip = button.render(graphics, left, top);
        List<Component> buttonTooltips = buttonTooltip == null ? List.of() : List.of(buttonTooltip);
        float shown = slide.started() ? slide.value(Tween.Ease.SINE_OUT) : 0.0f;
        if (!open) shown = slide.started() ? 1.0f - shown : 0.0f;
        int fieldWidth = Math.max(MIN_FIELD_WIDTH, font.width(hint) + 2 * PADDING);
        int width = Math.round((fieldWidth + 2 * INSET) * shown);
        if (width <= 2 * ButtonStyle.TOOL_PANEL.borderWidth()) {
            area = new Area(left, top, JournalSprites.ICON_SIZE, JournalSprites.ICON_SIZE);
            return buttonTooltips;
        }
        Area panel = new Area(left + JournalSprites.ICON_SIZE + ButtonStyle.MAP_TOOL_GAP, top + (JournalSprites.ICON_SIZE - FIELD_HEIGHT) / 2 - INSET, width, FIELD_HEIGHT + 2 * INSET);
        area = new Area(left, panel.y(), panel.right() - left, panel.height());
        controls.region(graphics, panel);
        ButtonStyle.TOOL_PANEL.draw(graphics, panel);
        Area fieldArea = new Area(panel.x() + INSET, panel.y() + INSET, fieldWidth, FIELD_HEIGHT);
        JournalGui.scissor(graphics, panel.x(), panel.y(), panel.right(), panel.bottom());
        MarkerArt.underline(graphics, fieldArea.x(), fieldArea.bottom() - 1, fieldArea.width(), false);
        field.setPosition(fieldArea.x(), fieldArea.y() + (FIELD_HEIGHT - font.lineHeight) / 2 + 1);
        field.setWidth(fieldArea.width());
        if (field.getValue().isEmpty()) {
            graphics.drawString(font, hint, fieldArea.x(), field.getY(), JournalPalette.INK_FADED, false);
        }
//#if MC >= 26.4
        //$$ field.extractRenderState(graphics);
//#else
        field.render(graphics, mouseX, mouseY, partialTick);
//#endif
        graphics.disableScissor();
        if (slide.running()) return buttonTooltips;
        boolean overField = controls.field(graphics, fieldArea, field);
        if (buttonTooltip != null) return buttonTooltips;
        return overField ? help : List.of();
    }

    boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (field == null || !open) return false;
        if (keyCode == InputConstants.KEY_ESCAPE && field.isFocused()) {
            clear();
            return true;
        }
        boolean enter = keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER;
        if (enter && !field.getValue().isEmpty() && (field.isFocused() || !JournalGui.controls().typing())) {
            jump.accept((modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1);
            return true;
        }
        if (!field.isFocused()) return false;
        field.keyPressed(keyCode, scanCode, modifiers);
        return true;
    }

    boolean charTyped(char codePoint, int modifiers) {
        return field != null && field.isFocused() && field.charTyped(codePoint, modifiers);
    }

    boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (field == null) return false;
//#if MC >= 26.1
        //$$ if (field.isFocused() && field.mouseClicked(WidgetClicks.at(mouseX, mouseY, button), false)) return true;
//#else
        if (field.isFocused() && field.mouseClicked(mouseX, mouseY, button)) return true;
//#endif
        return area.contains(mouseX, mouseY);
    }

    private void toggle() {
        JournalSounds.click();
        if (open) clear();
        else focus();
    }

    private void expand() {
        open = true;
        slide.start(SLIDE_SECONDS);
    }
}
