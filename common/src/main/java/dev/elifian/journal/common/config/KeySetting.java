package dev.elifian.journal.common.config;

import java.util.Locale;
import java.util.function.Predicate;
import org.jetbrains.annotations.Nullable;

public final class KeySetting extends Setting<String> {

    private final Predicate<String> known;

    public KeySetting(String key, String fallback, String comment, Predicate<String> known) {
        super(key, fallback, comment);
        this.known = known;
    }

    @Override
    @Nullable String parse(Object raw) {
        if (!(raw instanceof String name)) return null;
        String key = name.trim().toLowerCase(Locale.ROOT);
        return key.isEmpty() || known.test(key) ? key : null;
    }

    @Override
    @Nullable String read(String text) {
        return parse(text);
    }

    @Override
    String expected() {
        return "a key name such as \"p\" or \"[\", or \"\" for no key";
    }

    @Override
    String written(String value) {
        return Json5Writer.string(value);
    }
}
