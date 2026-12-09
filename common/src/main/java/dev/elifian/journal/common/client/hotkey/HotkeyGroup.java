package dev.elifian.journal.common.client.hotkey;

import dev.elifian.journal.common.config.Setting;
import dev.elifian.journal.common.config.SettingGroup;
import java.util.ArrayList;
import java.util.List;

public final class HotkeyGroup {

    private final String id;
    private final String comment;
    private final List<Hotkey> hotkeys = new ArrayList<>();

    HotkeyGroup(String id, String comment) {
        this.id = id;
        this.comment = comment;
    }

    Hotkey add(String key, String fallback, String comment) {
        Hotkey hotkey = new Hotkey(key, fallback, comment);
        hotkeys.add(hotkey);
        return hotkey;
    }

    SettingGroup settings() {
        List<Setting<?>> settings = hotkeys.stream().<Setting<?>>map(Hotkey::setting).toList();
        return new SettingGroup(id, comment, settings);
    }

    void refresh() {
        for (Hotkey hotkey : hotkeys) hotkey.refresh();
    }
}
