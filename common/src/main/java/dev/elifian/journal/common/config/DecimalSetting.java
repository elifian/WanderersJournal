package dev.elifian.journal.common.config;

import com.google.common.primitives.Doubles;
import org.jetbrains.annotations.Nullable;

/** A number setting; times are always seconds here and become ticks or milliseconds only in code. */
public final class DecimalSetting extends Setting<Double> {

    public static final double TICKS_PER_SECOND = 20.0;
    public static final double MILLIS_PER_SECOND = 1000.0;

    private final double min;
    private final double max;
    private final double step;
    private final Unit unit;

    public DecimalSetting(String key, double fallback, double min, double max, double step, Unit unit, String comment) {
        super(key, fallback, comment);
        this.min = min;
        this.max = max;
        this.step = step;
        this.unit = unit;
    }

    /** Reads a file that still has this value under {@code key}, in old units of which {@code perUnit} make one unit here: {@code formerly("delayTicks", 20)}. */
    public DecimalSetting formerly(String key, double perUnit) {
        rename(key, perUnit);
        return this;
    }

    public double value() {
        return get();
    }

    public float fraction() {
        return get().floatValue();
    }

    public int ticks() {
        return (int) Math.round(get() * TICKS_PER_SECOND);
    }

    public long millis() {
        return Math.round(get() * MILLIS_PER_SECOND);
    }

    public double min() {
        return min;
    }

    public double max() {
        return max;
    }

    public double step() {
        return step;
    }

    public Unit unit() {
        return unit;
    }

    @Override
    @Nullable Double parse(Object raw) {
        if (!(raw instanceof Number number)) return null;
        double decimal = number.doubleValue();
        return decimal >= min && decimal <= max ? decimal : null;
    }

    @Override
    @Nullable Double read(String text) {
        Double decimal = Doubles.tryParse(text.trim());
        return decimal == null ? null : parse(decimal);
    }

    @Override
    String expected() {
        return "a number from " + Json5Writer.number(min) + " to " + Json5Writer.number(max);
    }

    @Override
    String accepted() {
        return Json5Writer.number(min) + " to " + Json5Writer.number(max);
    }

    @Override
    String written(Double value) {
        return Json5Writer.number(value);
    }
}
