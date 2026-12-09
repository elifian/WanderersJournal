package dev.elifian.journal.common.client.config;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.JournalButton;
import dev.elifian.journal.common.client.gui.JournalControls;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalIcon;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.marker.MarkerArt;
import dev.elifian.journal.common.config.ChoiceSetting;
import dev.elifian.journal.common.config.DecimalSetting;
import dev.elifian.journal.common.config.IdChoiceSetting;
import dev.elifian.journal.common.config.Setting;
import dev.elifian.journal.common.config.SettingGroup;
import dev.elifian.journal.common.config.Toggle;
import dev.elifian.journal.common.config.Unit;
import dev.elifian.journal.common.config.WholeSetting;
import dev.elifian.journal.common.platform.Services;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.gui.WidgetClicks;
//$$ import net.minecraft.client.input.CharacterEvent;
//#endif

final class ConfigList {

    private static final int ROW_HEIGHT = 16;
    private static final int GROUP_HEIGHT = 18;
    private static final int GROUP_MARK_SIZE = 8;
    private static final int GROUP_MARK_GAP = 3;
    private static final int GROUP_BAND_PAD = 2;
    private static final int GROUP_INSET = 4;
    private static final NineSlice GROUP_BAND = NineSlice.art("config/group_band", 24, 4, NineSlice.Fill.STRETCH);
    private static final ResourceLocation GROUP_MARK = WanderersJournal.id("textures/gui/journal/config/group_mark.png");
    private static final int CONTROL_WIDTH = 80;
    private static final int BUTTON = JournalIcon.SIZE;
    private static final int GAP = 3;
    private static final int LINE_GAP = 1;
    private static final int SCROLL_WIDTH = 3;
    private static final int SCROLL_STEP = 2 * ROW_HEIGHT;
    private static final int MIN_THUMB = 8;
    private static final int MAX_SLIDER_STEPS = 256;
    private static final double MAX_SLIDER_RANGE = 100.0;
    private static final NineSlice SCROLL_TRACK = NineSlice.art("config/scroll_track", 6, 2, NineSlice.Fill.STRETCH);
    private static final NineSlice SCROLL_THUMB = NineSlice.art("config/scroll_thumb", 6, 2, NineSlice.Fill.STRETCH);

    private final JournalControls controls;
    private final Font font = JournalFonts.font();
    private final List<Row> rows = new ArrayList<>();
    private Area area = Area.EMPTY;
    private int scroll;
    private int maxScroll;
    private int thumbHeight;
    private boolean scrolling;
    private @Nullable SettingSlider grabbed;

    ConfigList(JournalControls controls) {
        this.controls = controls;
    }

    void show(ConfigTab tab, String query) {
        rows.clear();
        scroll = 0;
        scrolling = false;
        grabbed = null;
        Component unavailable = tab.unavailable();
        if (unavailable != null) {
            rows.add(new NoteRow(unavailable, JournalPalette.INK_SOFT));
            return;
        }
        String filter = query.trim().toLowerCase(Locale.ROOT);
        for (SettingGroup group : tab.file.groups()) {
            List<Row> found = new ArrayList<>();
            for (Setting<?> setting : group.settings()) {
                String path = group.path(setting);
                String text = tab.text(path, setting);
                String key = tab.key(path);
                Component label = Component.translatableWithFallback(key, setting.key());
                if (text == null || !matches(filter, label, path)) continue;
                found.add(row(tab, path, setting, text, label));
                if (Language.getInstance().has(key + ".note")) {
                    found.add(new NoteRow(Component.translatable(key + ".note"), JournalPalette.INK_FADED));
                }
            }
            if (found.isEmpty()) continue;
            rows.add(new GroupRow(Component.translatableWithFallback(tab.key(group.id()), group.id())));
            rows.addAll(found);
        }
        if (rows.isEmpty()) {
            rows.add(new NoteRow(Component.translatable("config.wanderers_journal.nothing_found"), JournalPalette.INK_SOFT));
        }
    }

    void refresh() {
        for (Row row : rows) row.refresh();
    }

    @Nullable List<Component> render(GuiGraphics graphics, Area shown, int mouseX, int mouseY, float partialTick) {
        area = shown;
        int rowWidth = area.width() - SCROLL_WIDTH - GAP;
        int content = 0;
        for (Row row : rows) content += row.height(rowWidth);
        maxScroll = Math.max(0, content - area.height());
        scroll = Math.clamp(scroll, 0, maxScroll);
        List<Component> tooltip = null;
        graphics.enableScissor(area.x(), area.y(), area.right(), area.bottom());
        int top = area.y() - scroll;
        for (Row row : rows) {
            int height = row.height(rowWidth);
            if (top + height > area.y() && top < area.bottom()) {
                List<Component> hovered = row.render(graphics, new Area(area.x(), top, rowWidth, height), mouseX, mouseY, partialTick);
                if (hovered != null) tooltip = hovered;
            }
            top += height;
        }
        graphics.disableScissor();
        if (maxScroll > 0) renderScrollbar(graphics);
        return tooltip;
    }

    void mouseClicked(double mouseX, double mouseY) {
        mouseDragged(mouseX, mouseY);
        for (Row row : rows) row.mouseClicked(mouseX, mouseY);
    }

    void mouseDragged(double mouseX, double mouseY) {
        if (grabbed != null) grabbed.drag(mouseX);
        if (scrolling) {
            scroll = Math.clamp((int) Math.round((mouseY - area.y() - thumbHeight / 2.0) * maxScroll / (area.height() - thumbHeight)), 0, maxScroll);
        }
    }

    void mouseReleased() {
        if (grabbed != null) grabbed.release();
        grabbed = null;
        scrolling = false;
    }

    void mouseScrolled(double amount) {
        scroll = Math.clamp(scroll - (int) Math.round(amount * SCROLL_STEP), 0, maxScroll);
    }

    boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        for (Row row : rows) if (row.keyPressed(keyCode, scanCode, modifiers)) return true;
        return false;
    }

    boolean charTyped(char codePoint, int modifiers) {
        for (Row row : rows) if (row.charTyped(codePoint, modifiers)) return true;
        return false;
    }

    private void renderScrollbar(GuiGraphics graphics) {
        Area bar = new Area(area.right() - SCROLL_WIDTH, area.y(), SCROLL_WIDTH, area.height());
        thumbHeight = Math.max(MIN_THUMB, area.height() * area.height() / (area.height() + maxScroll));
        controls.button(graphics, new Area(bar.x() - GAP, bar.y(), SCROLL_WIDTH + GAP, bar.height()), () -> scrolling = true);
        SCROLL_TRACK.draw(graphics, bar);
        SCROLL_THUMB.draw(graphics, bar.x(), bar.y() + (bar.height() - thumbHeight) * scroll / maxScroll, SCROLL_WIDTH, thumbHeight);
    }

    private Area clip(Area control) {
        int top = Math.max(control.y(), area.y());
        int bottom = Math.min(control.bottom(), area.bottom());
        return new Area(control.x(), top, control.width(), Math.max(0, bottom - top));
    }

    private FormattedCharSequence fitted(Component text, int width) {
        FormattedText shown = font.width(text) <= width ? text : FormattedText.composite(font.substrByWidth(text, width - font.width(CommonComponents.ELLIPSIS)), CommonComponents.ELLIPSIS);
        return Language.getInstance().getVisualOrder(shown);
    }

    private int textY(Area box) {
        return box.y() + (box.height() - font.lineHeight) / 2 + 1;
    }

    private static void renderReset(GuiGraphics graphics, JournalButton button) {
        button.drawFrame(graphics);
        JournalIcon.UNDO.glyph().draw(graphics, button);
    }

    private static boolean matches(String filter, Component label, String path) {
        return filter.isEmpty() || label.getString().toLowerCase(Locale.ROOT).contains(filter) || path.toLowerCase(Locale.ROOT).contains(filter);
    }

    private SettingRow row(ConfigTab tab, String path, Setting<?> setting, String text, Component label) {
        return switch (setting) {
            case Toggle toggle -> new CycleRow(tab, path, setting, text, label, List.of("true", "false"),
                    value -> Component.translatable(value.equals("true") ? "config.wanderers_journal.on" : "config.wanderers_journal.off"));
            case ChoiceSetting<?> choice -> new CycleRow(tab, path, setting, text, label, choice.choices(),
                    value -> Component.translatableWithFallback(tab.key(path) + "." + value, value));
            case IdChoiceSetting choice -> new CycleRow(tab, path, setting, text, label, choice.choices(), choice::name);
            case WholeSetting whole when whole.max() - whole.min() <= MAX_SLIDER_STEPS -> new SliderRow(tab, path, setting, text, label, whole.min(), whole.max(), whole.step(), suffix(whole.unit()));
            case DecimalSetting decimal when decimal.max() - decimal.min() <= MAX_SLIDER_RANGE -> new SliderRow(tab, path, setting, text, label, decimal.min(), decimal.max(), decimal.step(), suffix(decimal.unit()));
            default -> new TextRow(tab, path, setting, text, label, suffix(setting));
        };
    }

    private static String suffix(Setting<?> setting) {
        return switch (setting) {
            case WholeSetting whole -> suffix(whole.unit());
            case DecimalSetting decimal -> suffix(decimal.unit());
            default -> "";
        };
    }

    private static String suffix(Unit unit) {
        return unit == Unit.NONE ? "" : " " + Component.translatable("config.wanderers_journal.unit." + unit.name().toLowerCase(Locale.ROOT)).getString();
    }

    private abstract static class Row {

        int height(int width) {
            return ROW_HEIGHT;
        }

        abstract @Nullable List<Component> render(GuiGraphics graphics, Area row, int mouseX, int mouseY, float partialTick);

        void refresh() {
        }

        void mouseClicked(double mouseX, double mouseY) {
        }

        boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            return false;
        }

        boolean charTyped(char codePoint, int modifiers) {
            return false;
        }
    }

    private final class GroupRow extends Row {

        private final Component title;

        private GroupRow(Component title) {
            this.title = title;
        }

        @Override
        int height(int width) {
            return GROUP_HEIGHT;
        }

        @Override
        @Nullable List<Component> render(GuiGraphics graphics, Area row, int mouseX, int mouseY, float partialTick) {
            FormattedCharSequence text = fitted(title, row.width() - GROUP_INSET - GROUP_MARK_SIZE - GROUP_MARK_GAP - 1);
            int textY = row.bottom() - font.lineHeight - 3;
            GROUP_BAND.draw(graphics, row.x() - GROUP_BAND_PAD, textY - GROUP_BAND_PAD, row.width() + GROUP_BAND_PAD, font.lineHeight + 2 * GROUP_BAND_PAD);
            JournalSprites.blit(graphics, GROUP_MARK, row.x() + GROUP_INSET, textY + (font.lineHeight - GROUP_MARK_SIZE) / 2, GROUP_MARK_SIZE, GROUP_MARK_SIZE, GROUP_MARK_SIZE * JournalSprites.ART_SCALE, GROUP_MARK_SIZE * JournalSprites.ART_SCALE);
            graphics.drawString(font, text, row.x() + GROUP_INSET + GROUP_MARK_SIZE + GROUP_MARK_GAP, textY, JournalPalette.INK, false);
            return null;
        }
    }

    private final class NoteRow extends Row {

        private final Component text;
        private final int colour;
        private List<FormattedCharSequence> lines = List.of();
        private int linesWidth = -1;
        private int linesFont = -1;

        private NoteRow(Component text, int colour) {
            this.text = text;
            this.colour = colour;
        }

        @Override
        int height(int width) {
            return lines(width).size() * (font.lineHeight + LINE_GAP) + 2 * LINE_GAP;
        }

        @Override
        @Nullable List<Component> render(GuiGraphics graphics, Area row, int mouseX, int mouseY, float partialTick) {
            List<FormattedCharSequence> shown = lines(row.width());
            for (int i = 0; i < shown.size(); i++) {
                graphics.drawString(font, shown.get(i), row.x(), row.y() + LINE_GAP + i * (font.lineHeight + LINE_GAP), colour, false);
            }
            return null;
        }

        private List<FormattedCharSequence> lines(int width) {
            if (width != linesWidth || JournalFonts.revision() != linesFont) {
                lines = font.split(text, width);
                linesWidth = width;
                linesFont = JournalFonts.revision();
            }
            return lines;
        }
    }

    private abstract class SettingRow extends Row {

        final ConfigTab tab;
        final String path;
        final Setting<?> setting;
        private final Component label;
        private final List<Component> tooltip;
        private final List<Component> resetTooltip;
        private String shown;
        private boolean resettable;

        SettingRow(ConfigTab tab, String path, Setting<?> setting, String text, Component label) {
            this.tab = tab;
            this.path = path;
            this.setting = setting;
            this.label = label;
            this.shown = text;
            Component description = Component.translatableWithFallback(tab.key(path) + ".tooltip", setting.comment());
            Component fallback = Component.translatable("config.wanderers_journal.default", setting.defaultText());
            this.tooltip = List.of(label, description, fallback);
            this.resetTooltip = List.of(Component.translatable("config.wanderers_journal.reset"), fallback);
            this.resettable = !text.equals(setting.defaultText());
        }

        abstract boolean renderControl(GuiGraphics graphics, Area control, int mouseX, int mouseY, float partialTick);

        abstract void show(String text);

        boolean editing() {
            return false;
        }

        void change(String text, boolean done) {
            shown = text;
            tab.change(path, setting, text, done);
        }

        @Override
        void refresh() {
            String current = tab.text(path, setting);
            if (current == null) return;
            resettable = !current.equals(setting.defaultText());
            if (current.equals(shown) || editing()) return;
            shown = current;
            show(current);
        }

        @Override
        @Nullable List<Component> render(GuiGraphics graphics, Area row, int mouseX, int mouseY, float partialTick) {
            int buttonTop = row.y() + (row.height() - BUTTON) / 2;
            Area reset = new Area(row.right() - BUTTON, buttonTop, BUTTON, BUTTON);
            Area control = new Area(reset.x() - GAP - CONTROL_WIDTH, buttonTop, CONTROL_WIDTH, BUTTON);
            Area name = new Area(row.x(), row.y(), control.x() - GAP - row.x(), row.height());
            boolean labelHovered = controls.region(graphics, clip(name));
            graphics.drawString(font, fitted(label, name.width()), name.x(), textY(name), JournalPalette.INK, false);
            boolean controlHovered = renderControl(graphics, control, mouseX, mouseY, partialTick);
            JournalButton resetButton = controls.artButton(graphics, clip(reset), resettable, false, this::reset);
            resetButton.at(reset).draw(graphics, ConfigList::renderReset);
            if (resetButton.hovered()) return resetTooltip;
            return labelHovered || controlHovered ? tooltip : null;
        }

        private void reset() {
            JournalSounds.click();
            show(setting.defaultText());
            change(setting.defaultText(), true);
        }
    }

    private final class CycleRow extends SettingRow {

        private final List<String> values;
        private final Function<String, Component> name;
        private String value;

        private CycleRow(ConfigTab tab, String path, Setting<?> setting, String text, Component label, List<String> values, Function<String, Component> name) {
            super(tab, path, setting, text, label);
            this.values = values;
            this.name = name;
            this.value = text;
        }

        @Override
        boolean renderControl(GuiGraphics graphics, Area control, int mouseX, int mouseY, float partialTick) {
            JournalButton button = controls.artButton(graphics, clip(control), this::cycle);
            button.at(control).draw(graphics, this::renderCycle);
            return button.hovered();
        }

        private void renderCycle(GuiGraphics graphics, JournalButton button) {
            button.drawFrame(graphics);
            Area control = button.area();
            FormattedCharSequence text = fitted(name.apply(value), control.width() - 2 * GAP);
            graphics.drawString(font, text, control.x() + 1, textY(control), JournalPalette.INK, false);
        }

        @Override
        void show(String text) {
            value = text;
        }

        private void cycle() {
            JournalSounds.toggle();
            value = values.get((values.indexOf(value) + 1) % values.size());
            change(value, true);
        }
    }

    private final class SliderRow extends SettingRow {

        private final SettingSlider slider;

        private SliderRow(ConfigTab tab, String path, Setting<?> setting, String text, Component label, double min, double max, double step, String suffix) {
            super(tab, path, setting, text, label);
            this.slider = new SettingSlider(min, max, step, suffix, text, moved -> change(moved, false),
                    released -> change(released, true));
        }

        @Override
        boolean renderControl(GuiGraphics graphics, Area control, int mouseX, int mouseY, float partialTick) {
            boolean hovered = controls.button(graphics, clip(control), () -> grabbed = slider);
            slider.render(graphics, font, control, hovered || grabbed == slider);
            return hovered;
        }

        @Override
        void show(String text) {
            slider.show(text);
        }

        @Override
        boolean editing() {
            return slider.dragged();
        }
    }

    private final class TextRow extends SettingRow {

        private final EditBox box;
        private final String suffix;

        private TextRow(ConfigTab tab, String path, Setting<?> setting, String text, Component label, String suffix) {
            super(tab, path, setting, text, label);
            this.suffix = suffix;
            this.box = new EditBox(font, 0, 0, CONTROL_WIDTH - 2 - font.width(suffix), BUTTON - 3, label);
            box.setBordered(false);
            box.setMaxLength(Short.MAX_VALUE);
            box.setTextColor(JournalPalette.INK);
            Services.PLATFORM.setTextShadow(box, false);
            box.setValue(text);
            box.setResponder(this::typed);
        }

        @Override
        boolean renderControl(GuiGraphics graphics, Area control, int mouseX, int mouseY, float partialTick) {
            boolean hovered = controls.field(graphics, clip(control), box);
            box.setPosition(control.x() + 1, control.y() + 3);
            MarkerArt.underline(graphics, control.x(), control.bottom() - 1, control.width(), false);
//#if MC >= 26.4
            //$$ box.extractRenderState(graphics);
//#else
            box.render(graphics, mouseX, mouseY, partialTick);
//#endif
            graphics.drawString(font, suffix, control.right() - font.width(suffix), box.getY() + 1, JournalPalette.INK, false);
            return hovered;
        }

        @Override
        void show(String text) {
            box.setValue(text);
        }

        @Override
        boolean editing() {
            return box.isFocused();
        }

        @Override
        void mouseClicked(double mouseX, double mouseY) {
//#if MC >= 26.1
            //$$ if (box.isFocused()) box.mouseClicked(WidgetClicks.at(mouseX, mouseY, InputConstants.MOUSE_BUTTON_LEFT), false);
//#else
            if (box.isFocused()) box.mouseClicked(mouseX, mouseY, InputConstants.MOUSE_BUTTON_LEFT);
//#endif
        }

        @Override
        boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (!box.isFocused()) return false;
            if (keyCode == InputConstants.KEY_ESCAPE || keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                box.setFocused(false);
            } else {
                box.keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }

        @Override
        boolean charTyped(char codePoint, int modifiers) {
            return box.isFocused() && box.charTyped(codePoint, modifiers);
        }

        private void typed(String text) {
            boolean valid = setting.accepts(text);
            box.setTextColor(valid ? JournalPalette.INK : JournalPalette.INK_RED);
            if (valid && !text.equals(tab.text(path, setting))) change(text, true);
        }
    }
}
