package dev.elifian.journal.common.module;

import dev.elifian.journal.common.config.Setting;
import dev.elifian.journal.common.config.SettingGroup;
import dev.elifian.journal.common.config.Toggle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class ModuleToggles {

    private final Map<JournalModule, Toggle> toggles = new EnumMap<>(JournalModule.class);
    private final SettingGroup group;

    public ModuleToggles(Predicate<JournalModule> fallback, String comment, String effect) {
        List<Setting<?>> settings = new ArrayList<>();
        for (JournalModule module : JournalModule.values()) {
            Toggle toggle = new Toggle(module.id(), fallback.test(module), module.about() + "; " + effect);
            toggles.put(module, toggle);
            settings.add(toggle);
        }
        group = new SettingGroup("modules", comment, settings);
    }

    public SettingGroup group() {
        return group;
    }

    public Set<JournalModule> enabled() {
        return JournalModule.where(module -> toggles.get(module).on());
    }
}
