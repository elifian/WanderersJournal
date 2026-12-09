package dev.elifian.journal.common.config;

import com.google.common.primitives.Ints;
import org.jetbrains.annotations.Nullable;

public final class WholeSetting extends Setting<Integer> {

    private final int min;
    private final int max;
    private final int step;
    private final Unit unit;

    public WholeSetting(String key, int fallback, int min, int max, int step, Unit unit, String comment) {
        super(key, fallback, comment);
        this.min = min;
        this.max = max;
        this.step = step;
        this.unit = unit;
    }

    /** Reads a file that still has this value under {@code key}, in old units of which {@code perUnit} make one unit here. */
    public WholeSetting formerly(String key, double perUnit) {
        rename(key, perUnit);
        return this;
    }

    public int value() {
        return get();
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public int step() {
        return step;
    }

    public Unit unit() {
        return unit;
    }

    @Override
    @Nullable Integer parse(Object raw) {
        if (!(raw instanceof Number number) || number.doubleValue() != Math.rint(number.doubleValue())) return null;
        double whole = number.doubleValue();
        return whole < min || whole > max ? null : (int) whole;
    }

    @Override
    @Nullable Integer read(String text) {
        Integer whole = Ints.tryParse(text.trim());
        return whole == null ? null : parse(whole);
    }

    @Override
    String expected() {
        return "a whole number from " + min + " to " + max;
    }

    @Override
    String accepted() {
        return min + " to " + max;
    }
}
