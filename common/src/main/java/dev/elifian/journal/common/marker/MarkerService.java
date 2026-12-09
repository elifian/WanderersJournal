package dev.elifian.journal.common.marker;

import dev.elifian.journal.common.item.ink.JournalInk;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.MarkerRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.PinMarkerC2SPacket;
import dev.elifian.journal.common.network.s2c.MarkerSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.PinSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.TeammateSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.TeammateSyncS2CPacket.Teammate;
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
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class MarkerService {

    private static final int RESYNC_TICKS = 100;
    private static final int GRAVE_CHECK_TICKS = 20;
    private static final int GRAVE_REACH_BLOCKS = 4;
    private static final int TAG_MERGE_BLOCKS = 8;

    private static final Map<UUID, Set<UUID>> SENT = new HashMap<>();
    private static final Set<UUID> SHOWING_TEAMMATES = new HashSet<>();

    private static MarkerInk syncedInk = MarkerInk.NONE;
    private static @Nullable Visibility syncedVisibility;

    private MarkerService() {
    }

    public static void onLogin(ServerPlayer player) {
        MarkerStorage storage = MarkerStorage.get(player.server);
        Function<UUID, String> teams = MarkerRules.teams(player.server);
        Set<UUID> visible = new HashSet<>();
        List<Marker> upserts = new ArrayList<>();
        for (Marker marker : storage.all()) {
            if (!MarkerRules.canSee(marker, player.getUUID(), teams)) continue;
            visible.add(marker.id());
            upserts.add(marker);
        }
        SENT.put(player.getUUID(), visible);
        for (UUID hidden : storage.pins(player.getUUID()).stream().filter(id -> !visible.contains(id)).toList()) {
            storage.setPinned(player.getUUID(), hidden, false);
        }
        NetworkProtocol.send(player, sync(true, upserts, List.of()));
        sendPins(player);
    }

    public static void onLogout(ServerPlayer player) {
        SENT.remove(player.getUUID());
        SHOWING_TEAMMATES.remove(player.getUUID());
    }

    public static void handle(ServerPlayer player, MarkerRequestC2SPacket request) {
        MinecraftServer server = player.server;
        MarkerStorage storage = MarkerStorage.get(server);
        Marker existing = storage.get(request.marker().id());
        Marker requested = request.marker().sanitized(existing, player.getUUID());
        if (requested == null) return;
        Marker sanitized = requested.filed(MapServer.book(player.getUUID()));
        MarkerInk ink = MarkerSettings.current().ink();
        if (existing != null) {
            if (!JournalModules.enabled(existing.module()) || !MarkerRules.canEdit(existing, player, MarkerRules.teams(server))) {
                return;
            }
            if (request.delete()) {
                retract(server, storage.remove(existing.id()));
                return;
            }
            if (JournalInk.spend(player, sanitized.inkRgb(), ink.cost(player, existing, sanitized))) {
                update(server, storage, sanitized);
            }
            return;
        }
        if (request.delete() || server.getLevel(sanitized.dim()) == null) return;
        Component refusal = MarkerSettings.current().refusal(storage.countManual(player.getUUID()));
        if (refusal != null) {
            JournalNotice.send(player, JournalNotice.Kind.MARKERS, refusal);
            return;
        }
        if (JournalInk.spend(player, sanitized.inkRgb(), ink.cost(player, null, sanitized))) {
            update(server, storage, sanitized);
        }
    }

    public static void handlePin(ServerPlayer player, PinMarkerC2SPacket request) {
        MarkerStorage storage = MarkerStorage.get(player.server);
        if (request.pinned()) {
            Marker marker = storage.get(request.marker());
            if (marker == null || !JournalModules.enabled(marker.module()) || !MarkerRules.canSee(marker, player.getUUID(), MarkerRules.teams(player.server))) {
                return;
            }
            if (MarkerRules.pinLimitReached(storage.pins(player.getUUID()), marker.id())) {
                JournalNotice.send(player, JournalNotice.Kind.MARKERS, MarkerRules.pinLimitText());
                return;
            }
        }
        if (storage.setPinned(player.getUUID(), request.marker(), request.pinned())) sendPins(player);
    }

    public static void onDeath(ServerPlayer player) {
        if (JournalModules.enabled(JournalModule.GRAVES)) addGrave(player);
    }

    public static void tick(MinecraftServer server) {
        int ticks = server.getTickCount();
        if (ticks % RESYNC_TICKS == 0) resync(server);
        if (JournalModules.enabled(JournalModule.TEAMMATES) && ticks % MarkerSettings.current().teammateTicks() == 0) {
            syncTeammates(server);
        }
        if (JournalModules.enabled(JournalModule.GRAVES) && ticks % GRAVE_CHECK_TICKS == 0) reclaimGraves(server);
    }

    private static void reclaimGraves(MinecraftServer server) {
        List<UUID> reclaimed = new ArrayList<>();
        for (Marker grave : MarkerStorage.get(server).all()) {
            if (!grave.tag().equals(Marker.DEATH_TAG)) continue;
            ServerPlayer owner = server.getPlayerList().getPlayer(grave.owner());
            if (owner != null && owner.isAlive() && grave.dim().equals(owner.level().dimension()) && Math.abs(grave.x() - owner.getBlockX()) <= GRAVE_REACH_BLOCKS && Math.abs(grave.z() - owner.getBlockZ()) <= GRAVE_REACH_BLOCKS) {
                reclaimed.add(grave.id());
            }
        }
        for (UUID grave : reclaimed) remove(server, grave);
    }

    public static @Nullable UUID place(ServerLevel level, UUID owner, ResourceLocation type, String label, String tag, int x, int z, Visibility visibility) {
        MinecraftServer server = level.getServer();
        MarkerStorage storage = MarkerStorage.get(server);
        String shortTag = StringUtil.truncateStringIfNecessary(tag, Marker.MAX_TAG, false);
        if (!shortTag.isEmpty() && tagNearby(storage, owner, shortTag, level.dimension(), x, z)) return null;
        Marker marker = new Marker(UUID.randomUUID(), type, Marker.fitLabel(label), level.dimension(), x, z, owner, visibility, true, shortTag);
        update(server, storage, marker);
        return marker.id();
    }

    private static boolean tagNearby(MarkerStorage storage, UUID owner, String tag, ResourceKey<Level> dim, int x, int z) {
        for (Marker marker : storage.all()) {
            if (marker.tag().equals(tag) && marker.owner().equals(owner) && marker.dim().equals(dim) && Math.abs(marker.x() - x) <= TAG_MERGE_BLOCKS && Math.abs(marker.z() - z) <= TAG_MERGE_BLOCKS) {
                return true;
            }
        }
        return false;
    }

    public static int removeAll(MinecraftServer server, Predicate<Marker> filter) {
        List<UUID> removed = MarkerStorage.get(server).all().stream().filter(filter).map(Marker::id).toList();
        for (UUID marker : removed) remove(server, marker);
        return removed.size();
    }

    public static boolean remove(MinecraftServer server, UUID marker) {
        Marker removed = MarkerStorage.get(server).remove(marker);
        if (removed == null) return false;
        retract(server, removed);
        return true;
    }

    public static void file(MinecraftServer server, UUID owner, UUID book) {
        MarkerStorage storage = MarkerStorage.get(server);
        List<Marker> filed = storage.all().stream().filter(marker -> marker.owner().equals(owner) && marker.visibility() == Visibility.PRIVATE && marker.journal().isEmpty()).toList();
        for (Marker marker : filed) update(server, storage, marker.filed(Optional.of(book)));
    }

    public static void put(MinecraftServer server, Marker marker) {
        update(server, MarkerStorage.get(server), marker);
    }

    private static void update(MinecraftServer server, MarkerStorage storage, Marker marker) {
        storage.put(marker);
        Function<UUID, String> teams = MarkerRules.teams(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<UUID> sent = SENT.computeIfAbsent(player.getUUID(), id -> new HashSet<>());
            if (MarkerRules.canSee(marker, player.getUUID(), teams)) {
                sent.add(marker.id());
                NetworkProtocol.send(player, sync(false, List.of(marker), List.of()));
            } else if (sent.remove(marker.id())) {
                NetworkProtocol.send(player, sync(false, List.of(), List.of(marker.id())));
                unpin(player, storage, List.of(marker.id()));
            }
        }
    }

    private static void retract(MinecraftServer server, Marker removed) {
        for (UUID owner : MarkerStorage.get(server).dropPins(removed.id())) {
            ServerPlayer pinner = server.getPlayerList().getPlayer(owner);
            if (pinner != null) sendPins(pinner);
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<UUID> sent = SENT.get(player.getUUID());
            if (sent != null && sent.remove(removed.id())) {
                NetworkProtocol.send(player, sync(false, List.of(), List.of(removed.id())));
            }
        }
    }

    private static void addGrave(ServerPlayer player) {
        MinecraftServer server = player.server;
        MarkerStorage storage = MarkerStorage.get(server);
        List<Marker> graves = storage.tagged(player.getUUID(), Marker.DEATH_TAG);
        for (int i = 0; i <= graves.size() - MarkerSettings.current().maxGraves(); i++) {
            retract(server, storage.remove(graves.get(i).id()));
        }
        update(server, storage, new Marker(UUID.randomUUID(), MarkerTypeIds.GRAVE, "", player.level().dimension(), player.getBlockX(), player.getBlockZ(), player.getUUID(), MarkerSettings.current().defaultVisibility(), true, Marker.DEATH_TAG).filed(MapServer.book(player.getUUID())));
    }

    private static void resync(MinecraftServer server) {
        Function<UUID, String> teams = MarkerRules.teams(server);
        MarkerStorage storage = MarkerStorage.get(server);
        MarkerSettings settings = MarkerSettings.current();
        boolean settingsChanged = !settings.ink().equals(syncedInk) || settings.defaultVisibility() != syncedVisibility;
        syncedInk = settings.ink();
        syncedVisibility = settings.defaultVisibility();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<UUID> sent = SENT.computeIfAbsent(player.getUUID(), id -> new HashSet<>());
            Set<UUID> visible = new HashSet<>();
            List<Marker> added = new ArrayList<>();
            for (Marker marker : storage.all()) {
                if (!MarkerRules.canSee(marker, player.getUUID(), teams)) continue;
                visible.add(marker.id());
                if (!sent.contains(marker.id())) added.add(marker);
            }
            List<UUID> removed = new ArrayList<>();
            for (UUID id : sent) if (!visible.contains(id)) removed.add(id);
            sent.clear();
            sent.addAll(visible);
            if (added.isEmpty() && removed.isEmpty() && !settingsChanged) continue;
            NetworkProtocol.send(player, sync(false, added, removed));
            unpin(player, storage, removed);
        }
    }

    private static void syncTeammates(MinecraftServer server) {
        Function<UUID, String> teams = MarkerRules.teams(server);
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        Map<String, List<ServerPlayer>> byTeam = new HashMap<>();
        for (ServerPlayer player : players) {
            String team = teams.apply(player.getUUID());
            if (!team.isEmpty() && !player.isSpectator()) {
                byTeam.computeIfAbsent(team, key -> new ArrayList<>()).add(player);
            }
        }
        for (ServerPlayer player : players) {
            if (!NetworkProtocol.accepts(player, TeammateSyncS2CPacket.TYPE)) continue;
            List<Teammate> teammates = new ArrayList<>();
            for (ServerPlayer other : byTeam.getOrDefault(teams.apply(player.getUUID()), List.of())) {
                if (other != player && other.level() == player.level() && teammates.size() < TeammateSyncS2CPacket.MAX_TEAMMATES) {
                    teammates.add(new Teammate(other.getUUID(), other.getGameProfile().getName(), other.level().dimension(), other.getBlockX(), other.getBlockZ(), other.getYHeadRot()));
                }
            }
            if (teammates.isEmpty() && !SHOWING_TEAMMATES.remove(player.getUUID())) continue;
            if (!teammates.isEmpty()) SHOWING_TEAMMATES.add(player.getUUID());
            NetworkProtocol.send(player, new TeammateSyncS2CPacket(teammates));
        }
    }

    private static void unpin(ServerPlayer player, MarkerStorage storage, List<UUID> markers) {
        boolean changed = false;
        for (UUID id : markers) changed |= storage.setPinned(player.getUUID(), id, false);
        if (changed) sendPins(player);
    }

    private static void sendPins(ServerPlayer player) {
        NetworkProtocol.send(player, new PinSyncS2CPacket(MarkerStorage.get(player.server).pins(player.getUUID())));
    }

    private static MarkerSyncS2CPacket sync(boolean replace, List<Marker> upserts, List<UUID> removed) {
        MarkerSettings settings = MarkerSettings.current();
        return new MarkerSyncS2CPacket(replace, settings.defaultVisibility(), settings.ink(), upserts, removed);
    }
}
