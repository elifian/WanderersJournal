package dev.elifian.journal.common.config;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.jetbrains.annotations.Nullable;

public final class ChoiceSetting<E extends Enum<E>> extends Setting<E> {

    private final E[] choices;

    public ChoiceSetting(String key, E fallback, String comment) {
        super(key, fallback, comment);
        this.choices = fallback.getDeclaringClass().getEnumConstants();
    }

    public List<String> choices() {
        return Arrays.stream(choices).map(ChoiceSetting::name).toList();
    }

    public void cycle() {
        set(choices[(get().ordinal() + 1) % choices.length]);
    }

    @Override
    @Nullable E parse(Object raw) {
        if (!(raw instanceof String name)) return null;
        for (E choice : choices) if (name(choice).equals(name.toLowerCase(Locale.ROOT))) return choice;
        return null;
    }

    @Override
    @Nullable E read(String text) {
        return parse(text);
    }

    @Override
    String expected() {
        return Arrays.stream(choices).map(choice -> Json5Writer.string(name(choice))).collect(Collectors.joining(", ", "one of ", ""));
    }

    @Override
    String text(E value) {
        return name(value);
    }

    @Override
    String written(E value) {
        return Json5Writer.string(name(value));
    }

    @Override
    String accepted() {
        List<String> names = Arrays.stream(choices).map(choice -> Json5Writer.string(name(choice))).toList();
        return names.size() < 2 ? names.get(0) : String.join(", ", names.subList(0, names.size() - 1)) + " or " + names.get(names.size() - 1);
    }

    private static String name(Enum<?> choice) {
        return choice.name().toLowerCase(Locale.ROOT);
    }
}
