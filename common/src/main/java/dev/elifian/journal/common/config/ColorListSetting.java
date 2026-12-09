package dev.elifian.journal.common.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jetbrains.annotations.Nullable;

public final class ColorListSetting extends Setting<List<Integer>> {

    private static final Pattern HEX = Pattern.compile("#?[0-9a-fA-F]{6}");
    public static final Codec<Integer> HEX_CODEC = Codec.STRING.comapFlatMap(ColorListSetting::parseColor, ColorListSetting::hex);

    public ColorListSetting(String key, String comment, String... fallback) {
        super(key, parseAll(Arrays.asList(fallback)), comment);
    }

    @Override
    @Nullable List<Integer> parse(Object raw) {
        return raw instanceof List<?> entries ? parseAll(entries) : null;
    }

    @Override
    @Nullable List<Integer> read(String text) {
        return parseAll(Arrays.stream(text.split(",")).map(String::trim).filter(code -> !code.isEmpty()).toList());
    }

    @Override
    String expected() {
        return "a list of hex colours such as [\"#8B3A3A\", \"#4E7A45\"]";
    }

    @Override
    String text(List<Integer> value) {
        return value.stream().map(ColorListSetting::hex).collect(Collectors.joining(", "));
    }

    @Override
    String written(List<Integer> value) {
        return value.stream().map(color -> Json5Writer.string(hex(color))).collect(Collectors.joining(", ", "[", "]"));
    }

    /** Parses {@code RRGGBB} with an optional leading {@code #}; null when the code is not six hex digits. */
    public static @Nullable Integer parseHex(String code) {
        if (!HEX.matcher(code).matches()) return null;
        return Integer.parseInt(code.startsWith("#") ? code.substring(1) : code, 16);
    }

    public static String hex(int color) {
        return String.format(Locale.ROOT, "#%06X", color & 0xFFFFFF);
    }

    private static DataResult<Integer> parseColor(String code) {
        Integer color = code.startsWith("#") ? parseHex(code) : null;
        return color == null ? DataResult.error(() -> "Not a #RRGGBB colour: " + code) : DataResult.success(color);
    }

    private static @Nullable List<Integer> parseAll(List<?> entries) {
        if (entries.isEmpty()) return null;
        Integer[] colors = new Integer[entries.size()];
        for (int i = 0; i < colors.length; i++) {
            Integer color = entries.get(i) instanceof String code ? parseHex(code) : null;
            if (color == null) return null;
            colors[i] = color;
        }
        return List.of(colors);
    }
}
