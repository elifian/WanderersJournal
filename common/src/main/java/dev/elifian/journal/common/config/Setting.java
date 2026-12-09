package dev.elifian.journal.common.config;

import java.util.Map;
import org.jetbrains.annotations.Nullable;

public abstract class Setting<T> {

    private final String key;
    private final T fallback;
    private final String comment;
    // Written by the owner thread (render, game or packet handler) and read by others; every value is immutable.
    private volatile T value;
    private @Nullable String formerKey;
    private double formerPerUnit = 1.0;

    Setting(String key, T fallback, String comment) {
        this.key = key;
        this.fallback = fallback;
        this.comment = comment;
        this.value = fallback;
    }

    public T get() {
        return value;
    }

    public void set(T value) {
        this.value = value;
    }

    public String key() {
        return key;
    }

    public String comment() {
        return comment;
    }

    public String text() {
        return text(value);
    }

    public String defaultText() {
        return text(fallback);
    }

    public boolean accepts(String text) {
        return read(text) != null;
    }

    public boolean applyText(String text) {
        T parsed = read(text);
        if (parsed == null) return false;
        value = parsed;
        return true;
    }

    abstract @Nullable T parse(Object raw);

    abstract @Nullable T read(String text);

    abstract String expected();

    /** A file that still holds the value under {@code key} gives it, counted in units of which {@code perUnit} make one unit of this setting. */
    void rename(String key, double perUnit) {
        formerKey = key;
        formerPerUnit = perUnit;
    }

    boolean apply(Map<?, ?> section) {
        Object raw = section.get(key);
        if (raw == null && formerKey != null) raw = former(section.get(formerKey));
        if (raw == null) {
            value = fallback;
            return true;
        }
        T parsed = parse(raw);
        if (parsed == null) return false;
        value = parsed;
        return true;
    }

    private @Nullable Object former(@Nullable Object raw) {
        return raw instanceof Number number && formerPerUnit != 1.0 ? number.doubleValue() / formerPerUnit : raw;
    }

    String text(T value) {
        return String.valueOf(value);
    }

    String written() {
        return written(value);
    }

    String written(T value) {
        return String.valueOf(value);
    }

    String accepted() {
        return expected();
    }

    String fileComment() {
        return comment + (comment.endsWith(".") ? "" : ".") + " Accepts " + accepted() + ", default " + written(fallback) + ".";
    }
}
