package dev.elifian.journal.common.client.rumor;

import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.s2c.RumorSyncS2CPacket;
import dev.elifian.journal.common.rumor.RumorCircle;
import java.util.List;

public final class ClientRumors {

    private static List<RumorCircle> rumors = List.of();
    private static int changes;

    private ClientRumors() {
    }

    public static void accept(RumorSyncS2CPacket sync) {
        rumors = List.copyOf(sync.rumors());
        changes++;
    }

    public static void clear() {
        rumors = List.of();
        changes++;
    }

    public static List<RumorCircle> all() {
        return ClientModules.enabled(JournalModule.RUMORS) ? rumors : List.of();
    }

    /** Returns a counter that grows whenever the synced rumors change. */
    public static int changes() {
        return changes;
    }
}
