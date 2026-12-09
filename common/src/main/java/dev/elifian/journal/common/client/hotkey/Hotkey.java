package dev.elifian.journal.common.client.hotkey;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.config.KeySetting;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class Hotkey {

    private static final String KEY_PREFIX = "key.keyboard.";
    private static final Map<String, String> SYMBOLS = Map.ofEntries(
            Map.entry("[", "left.bracket"),
            Map.entry("]", "right.bracket"),
            Map.entry(";", "semicolon"),
            Map.entry(",", "comma"),
            Map.entry(".", "period"),
            Map.entry("/", "slash"),
            Map.entry("\\", "backslash"),
            Map.entry("-", "minus"),
            Map.entry("=", "equal"),
            Map.entry("'", "apostrophe"),
            Map.entry("`", "grave.accent"));

    private final KeySetting setting;
    private int code = InputConstants.UNKNOWN.getValue();

    public Hotkey(String id, String fallback, String comment) {
        this.setting = new KeySetting(id, fallback, comment, Hotkey::exists);
    }

    public KeySetting setting() {
        return setting;
    }

    public void refresh() {
        code = setting.get().isEmpty() ? InputConstants.UNKNOWN.getValue() : key(setting.get()).getValue();
    }

    public boolean matches(int keyCode) {
        return code == keyCode;
    }

    public Component hint(Component tooltip) {
        if (setting.get().isEmpty()) return tooltip;
        return tooltip.copy().append(Component.literal(" [" + setting.get().toUpperCase(Locale.ROOT).replace('_', ' ') + "]").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static InputConstants.Key key(String name) {
        return InputConstants.getKey(KEY_PREFIX + SYMBOLS.getOrDefault(name, name.replace('_', '.')));
    }

    private static boolean exists(String name) {
        try {
            key(name);
            return true;
        } catch (IllegalArgumentException unknown) {
            return false;
        }
    }
}
