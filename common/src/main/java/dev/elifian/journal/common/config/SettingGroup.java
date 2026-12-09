package dev.elifian.journal.common.config;

import java.util.List;

public record SettingGroup(String id, String comment, List<Setting<?>> settings) {

    public SettingGroup(String id, String comment, Setting<?>... settings) {
        this(id, comment, List.of(settings));
    }

    public String path(Setting<?> setting) {
        return id + "." + setting.key();
    }
}
