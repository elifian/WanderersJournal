package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.config.ColorListSetting;
import dev.elifian.journal.common.platform.Services;
import java.util.function.IntConsumer;
import java.util.regex.Pattern;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class ColourPicker {

    public static final int FIELD_HEIGHT = JournalIcon.SIZE;
    public static final int SLIDER = 6;
    public static final int SLIDERS_HEIGHT = 2 * SLIDER + 1;
    private static final int HUE_WIDTH = 6;
    private static final int HUE_STEPS = 12;
    private static final int TONE_STEPS = 9;
    private static final int PICKER_GAP = 2;
    private static final String PREFIX = "#";
    private static final Pattern HEX = Pattern.compile("#?[0-9a-fA-F]{0,6}");
    private static final Pattern NOT_HEX = Pattern.compile("[^0-9a-fA-F]");
    private static final int DIGITS = 6;
    private static final Component HINT = Component.translatable("stroke.wanderers_journal.toolbar.hex_hint");

    private final int fieldWidth;
    private final IntConsumer picked;
    private final EditBox hex;
    private Area field = Area.EMPTY;
    private Area shade = Area.EMPTY;
    private Area hue = Area.EMPTY;
    private Area hueSlider = Area.EMPTY;
    private Area toneSlider = Area.EMPTY;
    private Picking picking = Picking.NONE;
    private int shownRgb = -1;
    private float hueValue;
    private float saturationValue;
    private float brightnessValue;

    public ColourPicker(int fieldWidth, IntConsumer picked) {
        Font font = JournalFonts.font();
        this.fieldWidth = fieldWidth;
        this.picked = picked;
        hex = new EditBox(font, 0, 0, fieldWidth - 4 - font.width(PREFIX), font.lineHeight, Component.translatable("stroke.wanderers_journal.toolbar.hex"));
        hex.setBordered(false);
        hex.setMaxLength(7);
        hex.setTextColor(JournalPalette.INK);
        Services.PLATFORM.setTextShadow(hex, false);
//#if MC < 26.1
        hex.setFilter(value -> HEX.matcher(value).matches());
//#endif
        hex.setResponder(this::typed);
    }

    public static int pickerWidth(int height) {
        return height + PICKER_GAP + HUE_WIDTH;
    }

    public EditBox field() {
        return hex;
    }

    public @Nullable Component renderSliders(GuiGraphics graphics, int left, int top, int width) {
        hueSlider = new Area(left, top, width, SLIDER);
        toneSlider = new Area(left, top + SLIDER + 1, width, SLIDER);
        JournalControls controls = JournalGui.controls();
        boolean overHue = controls.region(graphics, hueSlider);
        boolean overTone = controls.region(graphics, toneSlider);
        for (int step = 0; step < HUE_STEPS; step++) {
            fillStep(graphics, hueSlider, step, HUE_STEPS, rgb(step / (float) HUE_STEPS, 1.0f, 1.0f));
        }
        for (int step = 0; step < TONE_STEPS; step++) {
            fillStep(graphics, toneSlider, step, TONE_STEPS, toneRgb(hueValue, toneAt(step)));
        }
        outline(graphics, hueSlider.x(), hueSlider.y(), width, SLIDER, JournalPalette.INK);
        outline(graphics, toneSlider.x(), toneSlider.y(), width, SLIDER, JournalPalette.INK);
        if (shownRgb != -1) {
            stepMark(graphics, hueSlider, Math.round(hueValue * HUE_STEPS) % HUE_STEPS, HUE_STEPS);
            stepMark(graphics, toneSlider, Math.round(tone() * (TONE_STEPS - 1)), TONE_STEPS);
        }
        if (overHue) return Component.translatable("stroke.wanderers_journal.toolbar.hue");
        return overTone ? Component.translatable("stroke.wanderers_journal.toolbar.tone") : null;
    }

    public @Nullable Component renderField(GuiGraphics graphics, int left, int top, int mouseX, int mouseY, float partialTick) {
        field = new Area(left, top, fieldWidth, FIELD_HEIGHT);
        JournalGui.controls().field(graphics, field, hex);
        Font font = JournalFonts.font();
        int textX = left + 2 + font.width(PREFIX);
        int textY = top + (FIELD_HEIGHT - font.lineHeight) / 2 + 1;
        hex.setPosition(textX, textY);
        graphics.fill(left, top, left + fieldWidth, top + FIELD_HEIGHT, JournalPalette.PAPER);
        outline(graphics, left, top, fieldWidth, FIELD_HEIGHT, hex.getValue().length() == 6 ? JournalPalette.INK : JournalPalette.INK_FADED);
        graphics.drawString(font, PREFIX, left + 2, textY, JournalPalette.INK, false);
        if (hex.getValue().isEmpty()) graphics.drawString(font, HINT, textX, textY, JournalPalette.INK_FADED, false);
//#if MC >= 26.4
        //$$ hex.extractRenderState(graphics);
//#else
        hex.render(graphics, mouseX, mouseY, partialTick);
//#endif
        return field.contains(mouseX, mouseY) && !hex.isFocused() ? Component.translatable("stroke.wanderers_journal.toolbar.hex") : null;
    }

    public @Nullable Component renderPicker(GuiGraphics graphics, int left, int top, int width, int height) {
        int shadeWidth = width - PICKER_GAP - HUE_WIDTH;
        shade = new Area(left, top, shadeWidth, height);
        hue = new Area(left + shadeWidth + PICKER_GAP, top, HUE_WIDTH, height);
        JournalControls controls = JournalGui.controls();
        boolean hovered = controls.region(graphics, shade) | controls.region(graphics, hue);
        for (int i = 0; i < shadeWidth; i++) {
            graphics.fillGradient(shade.x() + i, shade.y(), shade.x() + i + 1, shade.bottom(), 0xFF000000 | rgb(hueValue, i / (float) (shadeWidth - 1), 1.0f), 0xFF000000);
        }
        for (int i = 0; i < height; i++) {
            graphics.fill(hue.x(), hue.y() + i, hue.right(), hue.y() + i + 1, 0xFF000000 | rgb(i / (float) height, 1.0f, 1.0f));
        }
        int markerX = shade.x() + Math.round(saturationValue * (shadeWidth - 1));
        int markerY = shade.y() + Math.round((1.0f - brightnessValue) * (height - 1));
        outline(graphics, markerX - 2, markerY - 2, 5, 5, brightnessValue > 0.5f ? JournalPalette.INK : JournalPalette.PAPER);
        int hueY = hue.y() + Math.round(hueValue * (height - 1));
        outline(graphics, shade.x(), shade.y(), shadeWidth, height, JournalPalette.INK);
        outline(graphics, hue.x(), hue.y(), HUE_WIDTH, height, JournalPalette.INK);
        outline(graphics, hue.x() - 1, hueY - 1, HUE_WIDTH + 2, 3, JournalPalette.INK);
        return hovered ? Component.translatable("stroke.wanderers_journal.toolbar.picker") : null;
    }

    public void show(int rgb) {
        if (rgb == shownRgb) return;
        shownRgb = rgb;
        shade(rgb);
        hex.setValue(format(rgb));
    }

    public void clear() {
        if (shownRgb == -1) return;
        shownRgb = -1;
        hex.setValue("");
    }

    public void hide() {
        field = Area.EMPTY;
        shade = Area.EMPTY;
        hue = Area.EMPTY;
        hueSlider = Area.EMPTY;
        toneSlider = Area.EMPTY;
        hex.setFocused(false);
    }

    public boolean contains(double x, double y) {
        return field.contains(x, y) || shade.contains(x, y) || hue.contains(x, y) || hueSlider.contains(x, y) || toneSlider.contains(x, y);
    }

    public boolean mouseClicked(double x, double y) {
        if (field.contains(x, y)) {
//#if MC >= 26.1
            //$$ hex.mouseClicked(WidgetClicks.at(x, y, InputConstants.MOUSE_BUTTON_LEFT), false);
//#else
            hex.mouseClicked(x, y, InputConstants.MOUSE_BUTTON_LEFT);
//#endif
            return true;
        }
        if (shade.contains(x, y)) picking = Picking.SHADE;
        else if (hue.contains(x, y)) picking = Picking.HUE;
        else if (hueSlider.contains(x, y)) picking = Picking.HUE_SLIDER;
        else if (toneSlider.contains(x, y)) picking = Picking.TONE;
        else return false;
        drag(x, y);
        return true;
    }

    public boolean mouseDragged(double x, double y) {
        if (picking == Picking.NONE) return false;
        drag(x, y);
        return true;
    }

    public boolean mouseReleased() {
        boolean wasPicking = picking != Picking.NONE;
        picking = Picking.NONE;
        return wasPicking;
    }

    private void drag(double x, double y) {
        switch (picking) {
            case SHADE -> {
                saturationValue = Math.clamp((float) (x - shade.x()) / (shade.width() - 1), 0.0f, 1.0f);
                brightnessValue = 1.0f - Math.clamp((float) (y - shade.y()) / (shade.height() - 1), 0.0f, 1.0f);
            }
            case HUE -> hueValue = Math.clamp((float) (y - hue.y()) / hue.height(), 0.0f, 1.0f);
            case HUE_SLIDER -> {
                hueValue = step(hueSlider, x, HUE_STEPS) / (float) HUE_STEPS;
                setTone(saturationValue == 0.0f || brightnessValue == 0.0f ? 0.5f : tone());
            }
            case TONE -> setTone(toneAt(step(toneSlider, x, TONE_STEPS)));
            case NONE -> {
                return;
            }
        }
        shownRgb = rgb(hueValue, saturationValue, brightnessValue);
        hex.setValue(format(shownRgb));
        picked.accept(shownRgb);
    }

    private static int step(Area slider, double x, int steps) {
        return Math.clamp((int) ((x - slider.x()) * steps / slider.width()), 0, steps - 1);
    }

    private static float toneAt(int step) {
        return step / (float) (TONE_STEPS - 1);
    }

    private static int stepLeft(Area slider, int step, int steps) {
        return slider.x() + step * slider.width() / steps;
    }

    private static void fillStep(GuiGraphics graphics, Area slider, int step, int steps, int rgb) {
        graphics.fill(stepLeft(slider, step, steps), slider.y(), stepLeft(slider, step + 1, steps), slider.bottom(), 0xFF000000 | rgb);
    }

    private float tone() {
        return brightnessValue < 1.0f ? 1.0f - brightnessValue / 2.0f : saturationValue / 2.0f;
    }

    private void setTone(float tone) {
        saturationValue = toneSaturation(tone);
        brightnessValue = toneBrightness(tone);
    }

    private static int toneRgb(float hue, float tone) {
        return rgb(hue, toneSaturation(tone), toneBrightness(tone));
    }

    private static int rgb(float hue, float saturation, float brightness) {
        return Mth.hsvToRgb(hue % 1.0f, saturation, brightness);
    }

    private static float toneSaturation(float tone) {
        return Math.min(1.0f, tone * 2.0f);
    }

    private static float toneBrightness(float tone) {
        return Math.min(1.0f, 2.0f - tone * 2.0f);
    }

    private static void stepMark(GuiGraphics graphics, Area slider, int step, int steps) {
        int left = stepLeft(slider, step, steps);
        int width = stepLeft(slider, step + 1, steps) - left;
        outline(graphics, left - 1, slider.y() - 1, width + 2, slider.height() + 2, JournalPalette.INK);
        outline(graphics, left, slider.y(), width, slider.height(), JournalPalette.PAPER);
    }

    private void typed(String value) {
        String digits = NOT_HEX.matcher(value).replaceAll("");
        digits = digits.substring(0, Math.min(digits.length(), DIGITS));
        if (!digits.equals(value)) {
            hex.setValue(digits);
            return;
        }
        Integer rgb = ColorListSetting.parseHex(value);
        if (rgb == null || rgb == shownRgb) return;
        shownRgb = rgb;
        shade(rgb);
        picked.accept(rgb);
    }

    private void shade(int rgb) {
        float red = (rgb >> 16 & 0xFF) / 255.0f;
        float green = (rgb >> 8 & 0xFF) / 255.0f;
        float blue = (rgb & 0xFF) / 255.0f;
        float max = Math.max(red, Math.max(green, blue));
        float range = max - Math.min(red, Math.min(green, blue));
        brightnessValue = max;
        saturationValue = max == 0.0f ? 0.0f : range / max;
        if (range == 0.0f) return;
        float sector = max == red ? (green - blue) / range : max == green ? 2.0f + (blue - red) / range : 4.0f + (red - green) / range;
        hueValue = Mth.positiveModulo(sector / 6.0f, 1.0f);
    }

    private static String format(int rgb) {
        return ColorListSetting.hex(rgb).substring(PREFIX.length());
    }

    private static void outline(GuiGraphics graphics, int x, int y, int width, int height, int colour) {
        graphics.fill(x, y, x + width, y + 1, colour);
        graphics.fill(x, y + height - 1, x + width, y + height, colour);
        graphics.fill(x, y + 1, x + 1, y + height - 1, colour);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, colour);
    }

    private enum Picking {
        NONE,
        SHADE,
        HUE,
        HUE_SLIDER,
        TONE
    }
}
