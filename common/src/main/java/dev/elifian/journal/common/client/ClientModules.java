package dev.elifian.journal.common.client;

import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.s2c.ModulesSyncS2CPacket;
import java.util.Set;

public final class ClientModules {

    private static final Set<JournalModule> LOCAL = Set.of(JournalModule.MINIMAP, JournalModule.MARKERS, JournalModule.TARGET, JournalModule.DRAWING, JournalModule.SEARCH, JournalModule.EXPORT, JournalModule.COMPASS);

    private static Set<JournalModule> synced = JournalModule.where(JournalModule::serverDefault);
    private static Set<JournalModule> chosen = JournalModule.where(JournalModule::clientDefault);
    private static int changes;

    private ClientModules() {
    }

    public static boolean enabled(JournalModule module) {
        return allowed().contains(module) && chosen.contains(module);
    }

    public static int changes() {
        return changes;
    }

    public static void accept(ModulesSyncS2CPacket sync) {
        synced = sync.modules();
        changes++;
    }

    public static void choose(Set<JournalModule> modules) {
        chosen = modules;
        changes++;
    }

    static void presenceChanged() {
        changes++;
    }

    static void leave() {
        synced = JournalModule.where(JournalModule::serverDefault);
        changes++;
    }

    private static Set<JournalModule> allowed() {
        if (ServerJournal.present()) return synced;
        return ServerJournal.local() ? LOCAL : Set.of();
    }
}
