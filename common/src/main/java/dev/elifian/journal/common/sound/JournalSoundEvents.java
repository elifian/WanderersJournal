package dev.elifian.journal.common.sound;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.platform.Services;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public final class JournalSoundEvents {

    private static final Map<String, SoundEvent> ALL = new LinkedHashMap<>();

    public static final SoundEvent UI_DELETE = create("ui.delete");
    public static final SoundEvent UI_CLICK = create("ui.click");
    public static final SoundEvent UI_TOGGLE = create("ui.toggle");
    public static final SoundEvent UI_TAB = create("ui.tab");
    public static final SoundEvent UI_PAGE = create("ui.page");
    public static final SoundEvent UI_PLACE = create("ui.place");
    public static final SoundEvent UI_SAVE = create("ui.save");
    public static final SoundEvent UI_CANCEL = create("ui.cancel");
    public static final SoundEvent UI_SELECT = create("ui.select");
    public static final SoundEvent UI_WRITE = create("ui.write");
    public static final SoundEvent JOURNAL_OPEN = create("journal.open");
    public static final SoundEvent JOURNAL_CLOSE = create("journal.close");
    public static final SoundEvent JOURNAL_DISCOVER = create("journal.discover");

    private JournalSoundEvents() {
    }

    public static void register() {
        ALL.forEach((name, event) -> Services.REGISTRY.register(BuiltInRegistries.SOUND_EVENT, name, () -> event));
    }

    private static SoundEvent create(String name) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(WanderersJournal.id(name));
        ALL.put(name, event);
        return event;
    }
}
