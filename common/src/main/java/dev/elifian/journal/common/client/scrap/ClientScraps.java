package dev.elifian.journal.common.client.scrap;

import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.c2s.ScrapRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.ScrapTearC2SPacket;
import dev.elifian.journal.common.network.s2c.ScrapDataS2CPacket;
import dev.elifian.journal.common.network.s2c.ScrapSyncS2CPacket;
import dev.elifian.journal.common.scrap.ScrapArea;
import dev.elifian.journal.common.scrap.ScrapSnapshot;
import dev.elifian.journal.common.scrap.TornPatch;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

public final class ClientScraps {

    private static final long RETRY_MILLIS = 15000L;
    private static final int KEPT_SNAPSHOTS = 256;
    private static final Map<UUID, ScrapSnapshot> SNAPSHOTS = new LinkedHashMap<>(16, 0.75f, true);
    private static final Map<UUID, Long> ASKED = new HashMap<>();
    private static int maxSize;
    private static List<TornPatch> torn = List.of();

    private ClientScraps() {
    }

    public static void accept(ScrapSyncS2CPacket sync) {
        maxSize = sync.maxSize();
        torn = sync.torn();
    }

    public static void accept(ScrapDataS2CPacket data) {
        ASKED.remove(data.id());
        SNAPSHOTS.put(data.id(), data.snapshot());
        if (SNAPSHOTS.size() > KEPT_SNAPSHOTS) SNAPSHOTS.remove(SNAPSHOTS.keySet().iterator().next());
    }

    public static void clear() {
        SNAPSHOTS.clear();
        ASKED.clear();
        maxSize = 0;
        torn = List.of();
        ScrapFrames.clear();
    }

    public static int maxSize() {
        return maxSize;
    }

    public static List<TornPatch> torn() {
        return ClientModules.enabled(JournalModule.SCRAPS) ? torn : List.of();
    }

    public static boolean torn(ScrapArea area) {
        for (TornPatch patch : torn()) {
            if (patch.overlaps(area)) return true;
        }
        return false;
    }

    public static @Nullable ScrapSnapshot snapshot(UUID id) {
        ScrapSnapshot snapshot = SNAPSHOTS.get(id);
        if (snapshot == null) ask(id);
        return snapshot;
    }

    public static void tear(ScrapArea area) {
        if (ClientModules.enabled(JournalModule.SCRAPS)) ServerJournal.send(new ScrapTearC2SPacket(area));
    }

    private static void ask(UUID id) {
        long now = Util.getMillis();
        ASKED.values().removeIf(asked -> now - asked >= RETRY_MILLIS);
        if (ASKED.containsKey(id) || ASKED.size() >= ScrapRequestC2SPacket.MAX_PENDING) return;
        ASKED.put(id, now);
        ServerJournal.send(new ScrapRequestC2SPacket(id));
    }
}
