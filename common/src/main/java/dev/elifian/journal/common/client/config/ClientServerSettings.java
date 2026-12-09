package dev.elifian.journal.common.client.config;

import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.config.SettingValue;
import dev.elifian.journal.common.network.c2s.ConfigEditC2SPacket;
import dev.elifian.journal.common.network.s2c.ConfigSyncS2CPacket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

public final class ClientServerSettings {

    private static final Map<String, String> VALUES = new HashMap<>();
    private static boolean editable;

    private ClientServerSettings() {
    }

    public static void accept(ConfigSyncS2CPacket sync) {
        editable = sync.editable();
        VALUES.clear();
        for (SettingValue value : sync.values()) VALUES.put(value.path(), value.text());
    }

    public static void clear() {
        editable = false;
        VALUES.clear();
    }

    static boolean editable() {
        return editable;
    }

    static @Nullable String text(String path) {
        return editable() ? VALUES.get(path) : null;
    }

    static void edit(String path, String text) {
        if (!editable()) return;
        VALUES.put(path, text);
        ServerJournal.send(new ConfigEditC2SPacket(List.of(new SettingValue(path, text))));
    }
}
