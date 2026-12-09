package dev.elifian.journal.common.client.config;

import com.google.common.primitives.Doubles;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.ButtonState;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.marker.MarkerArt;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class SettingSlider {

    private static final ResourceLocation HANDLE = WanderersJournal.id("textures/gui/journal/config/slider_handle.png");
    private static final int HANDLE_WIDTH = 5;
    private static final int HANDLE_HEIGHT = 9;
    private static final int HANDLE_ROWS = ButtonState.values().length;
    private static final int VALUE_WIDTH = 56;
    private static final int GAP = 4;

    private final double min;
    private final double max;
    private final double step;
    private final int decimals;
    private final String suffix;
    private final Consumer<String> moved;
    private final Consumer<String> released;
    private double value;
    private String shown;
    private boolean dragged;
    private Area track = Area.EMPTY;

    SettingSlider(double min, double max, double step, String suffix, String text, Consumer<String> moved, Consumer<String> released) {
        this.min = min;
        this.max = max;
        this.step = step;
        this.decimals = Math.max(0, BigDecimal.valueOf(step).stripTrailingZeros().scale());
        this.suffix = suffix;
        this.moved = moved;
        this.released = released;
        show(text);
    }

    boolean dragged() {
        return dragged;
    }

    void show(String text) {
        Double number = Doubles.tryParse(text);
        if (number != null) value = Math.clamp((number - min) / (max - min), 0.0, 1.0);
        shown = number == null ? format() : text;
    }


    void render(GuiGraphics graphics, Font font, Area area, boolean hovered) {
        track = new Area(area.x() + VALUE_WIDTH + GAP, area.y(), area.width() - VALUE_WIDTH - GAP, area.height());
        int lineY = area.y() + area.height() / 2 - 1;
        int handleX = track.x() + (int) Math.round(value * (track.width() - HANDLE_WIDTH));
        MarkerArt.underline(graphics, track.x(), lineY, track.width(), false);
        JournalSprites.art(graphics, HANDLE, handleX, area.y() + (area.height() - HANDLE_HEIGHT) / 2, HANDLE_WIDTH, HANDLE_HEIGHT, 0, ButtonState.of(true, hovered).ordinal() * HANDLE_HEIGHT, HANDLE_WIDTH, HANDLE_HEIGHT * HANDLE_ROWS);
        graphics.drawString(font, shown + suffix, area.x() + 1, area.y() + (area.height() - font.lineHeight) / 2 + 1, JournalPalette.INK, false);
    }

    void drag(double mouseX) {
        value = Math.clamp((mouseX - track.x() - HANDLE_WIDTH / 2.0) / (track.width() - HANDLE_WIDTH), 0.0, 1.0);
        show(format());
        dragged = true;
        moved.accept(shown);
    }

    void release() {
        if (!dragged) return;
        dragged = false;
        released.accept(shown);
    }

    private String format() {
        double snapped = Math.clamp(min + Math.round(value * (max - min) / step) * step, min, max);
        return BigDecimal.valueOf(snapped).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
