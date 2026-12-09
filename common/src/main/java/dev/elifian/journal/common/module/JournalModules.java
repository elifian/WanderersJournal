package dev.elifian.journal.common.module;

import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.s2c.ModulesSyncS2CPacket;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;

public final class JournalModules {

    // Snapshot publication: see ServerSettings.
    private static volatile Set<JournalModule> enabled = JournalModule.where(JournalModule::serverDefault);

    private JournalModules() {
    }

    public static boolean enabled(JournalModule module) {
        return enabled.contains(module);
    }

    public static void set(Set<JournalModule> modules) {
        enabled = modules;
    }

    public static void send(ServerPlayer player) {
        NetworkProtocol.sendIfPresent(player, new ModulesSyncS2CPacket(enabled));
    }
}
