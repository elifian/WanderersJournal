package dev.elifian.journal.common.config;

import org.jetbrains.annotations.Nullable;

public final class Toggle extends Setting<Boolean> {

    public Toggle(String key, boolean fallback, String comment) {
        super(key, fallback, comment);
    }

    public boolean on() {
        return get();
    }

    @Override
    @Nullable Boolean parse(Object raw) {
        return raw instanceof Boolean flag ? flag : null;
    }

    @Override
    @Nullable Boolean read(String text) {
        return switch (text) {
            case "true" -> true;
            case "false" -> false;
            default -> null;
        };
    }

    @Override
    String expected() {
        return "true or false";
    }
}
