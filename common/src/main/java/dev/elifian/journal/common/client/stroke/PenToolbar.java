package dev.elifian.journal.common.client.stroke;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.api.SectionLayout;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.ButtonLayout;
import dev.elifian.journal.common.client.gui.ButtonStyle;
import dev.elifian.journal.common.client.gui.ColourPicker;
import dev.elifian.journal.common.client.gui.InkGauge;
import dev.elifian.journal.common.client.gui.JournalButton;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalIcon;
import dev.elifian.journal.common.client.gui.JournalLayout;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.hotkey.Hotkeys;
import dev.elifian.journal.common.item.ink.JournalInk;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.stroke.StrokeStyle;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.gui.WidgetClicks;
//$$ import net.minecraft.client.input.CharacterEvent;
//#else
import org.lwjgl.glfw.GLFW;
//#endif

public final class PenToolbar {

    private static final int MARGIN_X = 1;
    private static final int MARGIN_Y = 7;
    private static final int PADDING = 5;
    private static final int ROW_GAP = 3;
    private static final int BUTTON = JournalIcon.SIZE;
    private static final int BUTTON_PITCH = BUTTON + 1;
    private static final int FIELD_WIDTH = 46;
    private static final int SLIDERS_WIDTH = 159;
    private static final int GAUGE_BAR_WIDTH = 32;
    private static final int PICKER_GAP = 2;
    private static final int GLYPH = 9;
    private static final ButtonLayout BUTTONS = ButtonLayout.row(ButtonLayout.Direction.RIGHT, ButtonStyle.TOOLBAR_GAP + PICKER_GAP, lookButtons(), actionButtons());

    private static @Nullable ColourPicker picker;
    private static Area panel = Area.EMPTY;
    private static @Nullable ResourceKey<Level> shownDimension;

    private PenToolbar() {
    }

    public static @Nullable Component render(GuiGraphics graphics, ResourceKey<Level> dimension, int mouseX, int mouseY, float partialTick) {
        ColourPicker colours = picker();
        boolean editing = Pen.editing() != null;
        if (!ClientModules.enabled(JournalModule.DRAWING) || !Pen.active() && !editing) {
            panel = Area.EMPTY;
            colours.hide();
            return null;
        }
        shownDimension = dimension;
        return JournalGui.controls().styled(ButtonStyle.STILL, () -> renderPanel(graphics, colours, mouseX, mouseY, partialTick));
    }

    private static @Nullable Component renderPanel(GuiGraphics graphics, ColourPicker colours, int mouseX, int mouseY, float partialTick) {
        Pen.Look look = Pen.look();
        colours.show(look.rgb());
        boolean inked = !JournalInk.free(Minecraft.getInstance().player);
        int rowsHeight = ColourPicker.SLIDERS_HEIGHT + ROW_GAP + BUTTON + (inked ? ROW_GAP + InkGauge.HEIGHT : 0);
        int pickerWidth = ColourPicker.pickerWidth(rowsHeight);
        int width = PADDING + SLIDERS_WIDTH + PADDING + pickerWidth + PADDING;
        int height = PADDING * 2 + rowsHeight;
        Area content = JournalGui.layout().contentArt(SectionLayout.WIDE);
        panel = new Area(content.x() + MARGIN_X, content.bottom() - MARGIN_Y - height, width, height);
        JournalGui.controls().region(graphics, panel);
        ButtonStyle.TOOL_PANEL.draw(graphics, panel);
        int left = panel.x() + PADDING;
        int top = panel.y() + PADDING;
        Component tooltip = colours.renderSliders(graphics, left, top, SLIDERS_WIDTH);
        int rowTop = top + ColourPicker.SLIDERS_HEIGHT + ROW_GAP;
        Component field = colours.renderField(graphics, left, rowTop, mouseX, mouseY, partialTick);
        if (field != null) tooltip = field;
        Component buttons = BUTTONS.render(graphics, left + FIELD_WIDTH + PICKER_GAP, rowTop);
        if (buttons != null) tooltip = buttons;
        if (inked) {
            Component gauge = InkGauge.render(graphics, left, rowTop + BUTTON + ROW_GAP, look.rgb(), 0, GAUGE_BAR_WIDTH);
            if (gauge != null) tooltip = gauge;
        }
        Component picking = colours.renderPicker(graphics, left + SLIDERS_WIDTH + PADDING, top, pickerWidth, rowsHeight);
        if (picking != null) tooltip = picking;
        return tooltip;
    }

    private static ButtonLayout lookButtons() {
        ButtonLayout.Button width = ButtonLayout.button(BUTTON, PenToolbar::widthGlyph, PenToolbar::widthText, PenToolbar::cycleWidth).hotkey(Hotkeys.WIDTH);
        ButtonLayout.Button style = ButtonLayout.button(BUTTON, PenToolbar::styleGlyph, PenToolbar::styleText, PenToolbar::cycleStyle).hotkey(Hotkeys.STYLE);
        ButtonLayout.Button visibility = ButtonLayout.button(BUTTON, PenToolbar::visibilityIcon, PenToolbar::visibilityText, PenToolbar::cycleVisibility).hotkey(Hotkeys.VISIBILITY).shownWhen(ServerJournal::present);
        return ButtonLayout.row(ButtonLayout.Direction.RIGHT, ButtonStyle.TOOLBAR_GAP, width, style, visibility);
    }

    private static ButtonLayout actionButtons() {
        BooleanSupplier drawing = () -> Pen.editing() == null;
        BooleanSupplier editing = () -> Pen.editing() != null;
        ButtonLayout.Button straight = ButtonLayout.button(BUTTON, PenToolbar::straightGlyph, () -> Component.translatable("stroke.wanderers_journal.toolbar.straight"), Pen::toggleStraight)
                .hotkey(Hotkeys.STRAIGHT)
                .shownWhen(drawing)
                .selectedWhen(Pen::straight);
        ButtonLayout.Button undo = ButtonLayout.button(BUTTON, JournalIcon.UNDO.glyph(), () -> Component.translatable("stroke.wanderers_journal.toolbar.undo"),
                () -> Pen.undo(shownDimension))
                .hotkey(Hotkeys.UNDO)
                .shownWhen(drawing)
                .enabledWhen(() -> ClientStrokes.lastOwn(shownDimension) != null);
        ButtonLayout.Button eraser = ButtonLayout.button(BUTTON, JournalIcon.ERASER.glyph(), () -> Component.translatable("stroke.wanderers_journal.toolbar.eraser"), Pen::toggleErasing)
                .hotkey(Hotkeys.ERASER)
                .shownWhen(drawing)
                .selectedWhen(Pen::erasing);
        ButtonLayout.Button delete = ButtonLayout.button(BUTTON, JournalIcon.DELETE.framed(), () -> Component.translatable("marker.wanderers_journal.popup.delete"), Pen::deleteSelected).shownWhen(editing);
        ButtonLayout.Button cancel = ButtonLayout.button(BUTTON, JournalIcon.CANCEL.framed(), () -> Component.translatable("marker.wanderers_journal.popup.cancel"), Pen::cancelEdit).shownWhen(editing);
        ButtonLayout.Button confirm = ButtonLayout.button(BUTTON, JournalIcon.CONFIRM.framed(), () -> Component.translatable("marker.wanderers_journal.popup.save"), Pen::confirmEdit).shownWhen(editing);
        return ButtonLayout.row(ButtonLayout.Direction.RIGHT, ButtonStyle.TOOLBAR_GAP, straight, undo, eraser, delete, cancel, confirm);
    }

    private static Component widthText() {
        return Component.translatable("stroke.wanderers_journal.toolbar.width", Pen.look().width());
    }

    private static Component styleText() {
        ResourceLocation style = Pen.look().style();
        return Component.translatable("stroke.wanderers_journal.toolbar.style", Component.translatableWithFallback("stroke." + style.getNamespace() + ".style." + style.getPath(), style.getPath()));
    }

    private static Component visibilityText() {
        return Component.translatable("marker.wanderers_journal.popup.visibility", Component.translatable("marker.wanderers_journal.visibility." + Pen.look().visibility().getSerializedName()));
    }

    private static void widthGlyph(GuiGraphics graphics, JournalButton button) {
        Area area = button.area();
        int thickness = Pen.look().width();
        int top = area.y() + (BUTTON - thickness) / 2;
        graphics.fill(area.x() + 2, top, area.x() + 2 + GLYPH, top + thickness, JournalPalette.INK);
    }

    private static void straightGlyph(GuiGraphics graphics, JournalButton button) {
        Area area = button.area();
        button.drawSelectedFrame(graphics);
        for (int i = 0; i < GLYPH; i++) {
            graphics.fill(area.x() + 2 + i, area.bottom() - 3 - i, area.x() + 3 + i, area.bottom() - 1 - i, JournalPalette.INK);
        }
    }

    public static boolean mouseClicked(double mouseX, double mouseY, int button) {
        JournalLayout layout = JournalGui.layout();
        double x = layout.artX(mouseX);
        double y = layout.artY(mouseY);
        if (!panel.contains(x, y)) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) picker().mouseClicked(x, y);
        return true;
    }

    public static boolean mouseDragged(double mouseX, double mouseY) {
        JournalLayout layout = JournalGui.layout();
        return picker().mouseDragged(layout.artX(mouseX), layout.artY(mouseY));
    }

    public static boolean mouseReleased() {
        return picker().mouseReleased();
    }

    public static boolean contains(double mouseX, double mouseY) {
        JournalLayout layout = JournalGui.layout();
        return panel.contains(layout.artX(mouseX), layout.artY(mouseY));
    }

    static boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        EditBox box = picker().field();
        if (!box.isFocused()) return shortcut(keyCode, modifiers);
        if (keyCode == InputConstants.KEY_ESCAPE || keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
            box.setFocused(false);
        } else {
            box.keyPressed(keyCode, scanCode, modifiers);
        }
        return true;
    }

    private static boolean shortcut(int keyCode, int modifiers) {
        if (!ClientModules.enabled(JournalModule.DRAWING) || (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) != 0) {
            return false;
        }
        boolean editing = Pen.editing() != null;
        if (!Pen.active() && !editing) return false;
        if (Hotkeys.WIDTH.matches(keyCode)) cycleWidth();
        else if (Hotkeys.STYLE.matches(keyCode)) cycleStyle();
        else if (Hotkeys.VISIBILITY.matches(keyCode) && ServerJournal.present()) cycleVisibility();
        else if (Hotkeys.PREVIOUS_COLOUR.matches(keyCode)) stepColour(-1);
        else if (Hotkeys.NEXT_COLOUR.matches(keyCode)) stepColour(1);
        else if (editing) return false;
        else if (Hotkeys.ERASER.matches(keyCode)) Pen.toggleErasing();
        else if (Hotkeys.STRAIGHT.matches(keyCode)) Pen.toggleStraight();
        else if (Hotkeys.UNDO.matches(keyCode) && shownDimension != null) Pen.undo(shownDimension);
        else return false;
        return true;
    }

    private static void stepColour(int step) {
        JournalSounds.select();
        recolour(PenPalette.step(Pen.look().rgb(), step));
    }

    public static boolean charTyped(char codePoint, int modifiers) {
        EditBox box = picker().field();
        if (!box.isFocused()) return false;
        box.charTyped(codePoint, modifiers);
        return true;
    }

    private static void recolour(int rgb) {
        Pen.setLook(Pen.look().withRgb(rgb));
    }

    private static ColourPicker picker() {
        if (picker == null) picker = new ColourPicker(FIELD_WIDTH, PenToolbar::recolour);
        return picker;
    }

    private static void cycleVisibility() {
        JournalSounds.toggle();
        Pen.setLook(Pen.look().nextVisibility());
    }

    private static void cycleWidth() {
        JournalSounds.toggle();
        Pen.setLook(Pen.look().nextWidth());
    }

    private static void cycleStyle() {
        JournalSounds.toggle();
        Pen.setLook(Pen.look().nextStyle());
    }

    private static void styleGlyph(GuiGraphics graphics, JournalButton button) {
        int left = button.area().x() + 2;
        int top = button.area().y() + (BUTTON - 2) / 2;
        StrokeStyle style = ClientStrokeStyles.get(Pen.look().style());
        int dash = style.solid() ? GLYPH : Math.max(2, Math.round(style.dash()));
        int period = dash + Math.max(1, Math.round(style.gap()) - 1);
        for (int x = left; x < left + GLYPH; x += period) {
            graphics.fill(x, top, Math.min(x + dash, left + GLYPH), top + 2, JournalPalette.INK);
        }
    }

    private static void visibilityIcon(GuiGraphics graphics, JournalButton button) {
        JournalIcon icon = switch (Pen.look().visibility()) {
            case PRIVATE -> JournalIcon.PRIVATE;
            case TEAM -> JournalIcon.TEAM;
            case PUBLIC -> JournalIcon.PUBLIC;
        };
        icon.framed().draw(graphics, button);
    }
}
