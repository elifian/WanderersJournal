package dev.elifian.journal.common.stroke;

import dev.elifian.journal.common.item.ink.JournalInk;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.marker.MarkerRules;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.StrokeRequestC2SPacket;
import dev.elifian.journal.common.network.s2c.StrokeSyncS2CPacket;
import dev.elifian.journal.common.notice.JournalNotice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

public final class StrokeService {

    private static final int RESYNC_TICKS = 100;
    private static final int PACKET_BUDGET_BYTES = 512 * 1024;
    private static final int STROKE_HEADER_BYTES = 64;
    private static final int POINT_BYTES = 4;

    private static final Map<UUID, Set<UUID>> SENT = new HashMap<>();
    private static boolean syncedFreeInk;

    private StrokeService() {
    }

    public static void onLogin(ServerPlayer player) {
        Function<UUID, String> teams = MarkerRules.teams(player.server);
        Set<UUID> visible = new HashSet<>();
        List<Stroke> upserts = new ArrayList<>();
        for (Stroke stroke : StrokeStorage.get(player.server).all()) {
            if (!visible(stroke, player.getUUID(), teams)) continue;
            visible.add(stroke.id());
            upserts.add(stroke);
        }
        SENT.put(player.getUUID(), visible);
        send(player, true, upserts, List.of());
    }

    public static void onLogout(ServerPlayer player) {
        SENT.remove(player.getUUID());
    }

    public static void handle(ServerPlayer player, StrokeRequestC2SPacket request) {
        MinecraftServer server = player.server;
        StrokeStorage storage = StrokeStorage.get(server);
        Stroke requested = StrokeStyles.checked(request.stroke());
        Stroke existing = storage.get(requested.id());
        if (existing != null) {
            if (!MarkerRules.canEdit(existing.owner(), existing.visibility(), existing.journal(), player, MarkerRules.teams(server))) {
                return;
            }
            Stroke edited = requested.restyled(existing);
            if (request.delete()) retract(server, storage.remove(existing.id()));
            else if (edited != null) edit(player, storage, existing, edited.filed(MapServer.book(player.getUUID())));
            return;
        }
        if (request.delete() || server.getLevel(requested.dim()) == null) return;
        Stroke accepted = requested.accepted(player.getUUID());
        if (accepted == null) return;
        Stroke stroke = accepted.filed(MapServer.book(player.getUUID()));
        Component refusal = StrokeSettings.current().refusal(storage.count(player.getUUID()), stroke);
        if (refusal != null) {
            JournalNotice.send(player, JournalNotice.Kind.LINES, refusal);
            return;
        }
        if (JournalInk.spend(player, stroke.rgb(), cost(stroke))) update(server, storage, stroke);
    }

    private static void edit(ServerPlayer player, StrokeStorage storage, Stroke existing, Stroke edited) {
        if (edited.rgb() != existing.rgb() && !JournalInk.spend(player, edited.rgb(), cost(edited))) return;
        update(player.server, storage, edited);
    }

    public static void file(MinecraftServer server, UUID owner, UUID book) {
        StrokeStorage storage = StrokeStorage.get(server);
        List<Stroke> filed = storage.all().stream().filter(stroke -> stroke.owner().equals(owner) && stroke.visibility() == Visibility.PRIVATE && stroke.journal().isEmpty()).toList();
        for (Stroke stroke : filed) update(server, storage, stroke.filed(Optional.of(book)));
    }

    public static int cost(Stroke stroke) {
        return Math.max(1, Mth.ceil(stroke.length()));
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % RESYNC_TICKS == 0) resync(server);
    }

    private static boolean visible(Stroke stroke, UUID viewer, Function<UUID, String> teams) {
        return JournalModules.enabled(JournalModule.DRAWING) && MarkerRules.canSee(stroke.owner(), stroke.visibility(), stroke.journal(), viewer, teams);
    }

    private static void update(MinecraftServer server, StrokeStorage storage, Stroke stroke) {
        storage.put(stroke);
        Function<UUID, String> teams = MarkerRules.teams(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<UUID> sent = SENT.computeIfAbsent(player.getUUID(), id -> new HashSet<>());
            if (visible(stroke, player.getUUID(), teams)) {
                sent.add(stroke.id());
                send(player, false, List.of(stroke), List.of());
            } else if (sent.remove(stroke.id())) send(player, false, List.of(), List.of(stroke.id()));
        }
    }

    private static void retract(MinecraftServer server, Stroke removed) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<UUID> sent = SENT.get(player.getUUID());
            if (sent != null && sent.remove(removed.id())) send(player, false, List.of(), List.of(removed.id()));
        }
    }

    private static void resync(MinecraftServer server) {
        boolean freeInk = JournalInk.free();
        boolean freeInkChanged = syncedFreeInk != freeInk;
        syncedFreeInk = freeInk;
        Function<UUID, String> teams = MarkerRules.teams(server);
        Iterable<Stroke> strokes = StrokeStorage.get(server).all();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<UUID> sent = SENT.getOrDefault(player.getUUID(), Set.of());
            Set<UUID> visible = new HashSet<>();
            List<Stroke> added = new ArrayList<>();
            for (Stroke stroke : strokes) {
                if (!visible(stroke, player.getUUID(), teams)) continue;
                visible.add(stroke.id());
                if (!sent.contains(stroke.id())) added.add(stroke);
            }
            List<UUID> removed = new ArrayList<>();
            for (UUID id : sent) if (!visible.contains(id)) removed.add(id);
            SENT.put(player.getUUID(), visible);
            if (added.isEmpty() && removed.isEmpty() && !freeInkChanged) continue;
            send(player, false, added, removed);
        }
    }

    private static void send(ServerPlayer player, boolean full, List<Stroke> upserts, List<UUID> removed) {
        boolean freeInk = JournalInk.free();
        int from = 0;
        int bytes = 0;
        boolean first = true;
        for (int i = 0; i < upserts.size(); i++) {
            int size = STROKE_HEADER_BYTES + upserts.get(i).points() * POINT_BYTES;
            if (bytes + size > PACKET_BUDGET_BYTES && i > from) {
                NetworkProtocol.send(player, new StrokeSyncS2CPacket(full && first, freeInk, upserts.subList(from, i), List.of()));
                first = false;
                from = i;
                bytes = 0;
            }
            bytes += size;
        }
        NetworkProtocol.send(player, new StrokeSyncS2CPacket(full && first, freeInk, upserts.subList(from, upserts.size()), removed));
    }
}
