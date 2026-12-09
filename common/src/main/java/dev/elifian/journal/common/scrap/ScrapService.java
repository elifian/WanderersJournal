package dev.elifian.journal.common.scrap;

import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.item.MapScrap;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerRules;
import dev.elifian.journal.common.marker.MarkerStorage;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.ScrapPasteC2SPacket;
import dev.elifian.journal.common.network.c2s.ScrapRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.ScrapTearC2SPacket;
import dev.elifian.journal.common.network.s2c.ScrapDataS2CPacket;
import dev.elifian.journal.common.network.s2c.ScrapSyncS2CPacket;
import dev.elifian.journal.common.notice.JournalNotice;
import dev.elifian.journal.common.stroke.Stroke;
import dev.elifian.journal.common.stroke.StrokeStorage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.3
//$$ import net.minecraft.util.Prediction;
//#endif

public final class ScrapService {

    private static final int RESYNC_TICKS = 100;
    private static final int LINE_MARGIN_BLOCKS = 4;

    private static final Map<UUID, Integer> LAST_TEAR = new HashMap<>();
    private static final Map<UUID, Set<UUID>> PENDING = new HashMap<>();
    private static final Map<UUID, Synced> SYNCED = new HashMap<>();
    private static final Set<String> HEALED = new HashSet<>();

    private ScrapService() {
    }

    private record Synced(int maxSize, @Nullable String owner, int revision) {
    }

    public static void onLogin(ServerPlayer player) {
        SYNCED.remove(player.getUUID());
        sync(player, MapServer.current());
    }

    public static void onLogout(ServerPlayer player) {
        LAST_TEAR.remove(player.getUUID());
        PENDING.remove(player.getUUID());
        SYNCED.remove(player.getUUID());
    }

    public static void onServerStopped() {
        LAST_TEAR.clear();
        PENDING.clear();
        SYNCED.clear();
        HEALED.clear();
        ScrapStorage.clear();
    }

    public static void tear(ServerPlayer player, ScrapTearC2SPacket request) {
        ScrapSettings settings = ScrapSettings.current();
        ScrapArea area = request.area();
        MinecraftServer server = player.server;
        MapServer map = MapServer.current();
        String owner = map == null ? null : map.owner(player);
        if (owner == null || server.getLevel(area.dimension()) == null) return;
        if (area.width() > settings.maxSize() || area.height() > settings.maxSize()) {
            JournalNotice.send(player, JournalNotice.Kind.SCRAPS, Component.translatable("message.wanderers_journal.scrap_too_large", settings.maxSize()));
            return;
        }
        boolean marked = settings.afterTearing() == AfterTearing.MARK;
        if (marked && TornAreas.get(server).overlaps(owner, area)) {
            JournalNotice.send(player, JournalNotice.Kind.SCRAPS, Component.translatable("message.wanderers_journal.scrap_torn"));
            return;
        }
        Integer last = LAST_TEAR.get(player.getUUID());
        if (last != null && server.getTickCount() - last < settings.cooldownTicks()) return;
        if (settings.requireJournal() && JournalItems.find(player).isEmpty()) {
            JournalNotice.send(player, JournalNotice.Kind.JOURNAL, Component.translatable("message.wanderers_journal.no_journal"));
            return;
        }
        LAST_TEAR.put(player.getUUID(), server.getTickCount());
        UUID id = UUID.randomUUID();
        if (!ScrapStorage.put(server, id, capture(server, map, owner, player.getUUID(), area))) {
            JournalNotice.send(player, JournalNotice.Kind.SCRAPS, Component.translatable("message.wanderers_journal.scrap_failed"));
            return;
        }
        ItemStack scrap = new ItemStack(JournalItems.mapScrapItem());
        scrap.set(JournalItems.mapScrap(), new MapScrap(id, area));
//#if MC >= 26.3
        //$$ if (!player.getInventory().add(scrap)) player.drop(scrap, false, Prediction.SERVER_ONLY);
//#else
        if (!player.getInventory().add(scrap)) player.drop(scrap, false);
//#endif
        if (!marked) return;
        TornPatch patch = TornPatch.of(area, (chunkX, chunkZ) -> map.knows(owner, area.dimension(), chunkX, chunkZ));
        if (patch.healed()) return;
        TornAreas.get(server).add(owner, patch, settings.maxTornChunks());
        map.forget(owner, area);
        syncOwner(server, map, owner);
    }

    public static void explored(MinecraftServer server, String owner, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        if (TornAreas.get(server).explored(owner, dimension, chunkX, chunkZ)) HEALED.add(owner);
    }

    public static boolean pasteEnabled() {
        return ScrapSettings.current().pasteBack() && JournalModules.enabled(JournalModule.SCRAPS);
    }

    public static void handlePaste(ServerPlayer player, ScrapPasteC2SPacket request) {
        if (player.hasInfiniteMaterials() && pasteEnabled()) paste(player, request.id());
    }

    public static boolean paste(ServerPlayer player, UUID id) {
        MinecraftServer server = player.server;
        MapServer map = MapServer.current();
        String owner = map == null ? null : map.owner(player);
        if (owner == null) return false;
        ScrapSnapshot snapshot = ScrapStorage.get(server, id);
        ServerLevel level = snapshot == null ? null : server.getLevel(snapshot.area().dimension());
        if (snapshot == null || level == null) {
            JournalNotice.send(player, JournalNotice.Kind.SCRAPS, Component.translatable("message.wanderers_journal.scrap_missing"));
            return false;
        }
        ScrapArea area = snapshot.area();
        int learned = 0;
        for (int chunkZ = area.minChunkZ(); chunkZ <= area.maxChunkZ(); chunkZ++) {
            for (int chunkX = area.minChunkX(); chunkX <= area.maxChunkX(); chunkX++) {
                short tile = snapshot.tile(chunkX, chunkZ);
                if (tile == 0 || map.knows(owner, area.dimension(), chunkX, chunkZ)) continue;
                map.importKnowledge(player, level, chunkX, chunkZ, snapshot.palette().get(tile));
                learned++;
            }
        }
        int healed = TornAreas.get(server).heal(owner, area);
        if (healed > 0) HEALED.add(owner);
        if (learned + healed == 0) {
            JournalNotice.send(player, JournalNotice.Kind.SCRAPS, Component.translatable("message.wanderers_journal.scrap_nothing_new"));
            return false;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.0f);
        JournalNotice.send(player, JournalNotice.Kind.SCRAPS, Component.translatable("message.wanderers_journal.scrap_pasted", learned + healed));
        return true;
    }

    public static void request(ServerPlayer player, ScrapRequestC2SPacket request) {
        Set<UUID> pending = PENDING.computeIfAbsent(player.getUUID(), id -> new LinkedHashSet<>());
        if (pending.size() < ScrapRequestC2SPacket.MAX_PENDING) pending.add(request.id());
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Set<UUID> pending = PENDING.get(player.getUUID());
            if (pending != null && !pending.isEmpty()) sendSnapshot(player, pending);
        }
        MapServer map = MapServer.current();
        if (!HEALED.isEmpty() && map != null) {
            for (String owner : HEALED) syncOwner(server, map, owner);
        }
        HEALED.clear();
        if (server.getTickCount() % RESYNC_TICKS != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) sync(player, map);
    }

    private static void syncOwner(MinecraftServer server, MapServer map, String owner) {
        for (ServerPlayer reader : server.getPlayerList().getPlayers()) {
            if (owner.equals(map.owner(reader))) sync(reader, map);
        }
    }

    private static void sendSnapshot(ServerPlayer player, Set<UUID> pending) {
        Iterator<UUID> iterator = pending.iterator();
        UUID id = iterator.next();
        iterator.remove();
        ScrapSnapshot snapshot = ScrapStorage.get(player.server, id);
        if (snapshot != null) NetworkProtocol.send(player, new ScrapDataS2CPacket(id, snapshot));
    }

    private static void sync(ServerPlayer player, @Nullable MapServer map) {
        ScrapSettings settings = ScrapSettings.current();
        String owner = map == null || settings.afterTearing() != AfterTearing.MARK || !JournalModules.enabled(JournalModule.SCRAPS) ? null : map.owner(player);
        TornAreas torn = TornAreas.get(player.server);
        Synced synced = new Synced(settings.maxSize(), owner, owner == null ? 0 : torn.revision(owner));
        if (synced.equals(SYNCED.put(player.getUUID(), synced))) return;
        NetworkProtocol.send(player, new ScrapSyncS2CPacket(settings.maxSize(), owner == null ? List.of() : torn.of(owner)));
    }

    private static ScrapSnapshot capture(MinecraftServer server, MapServer map, String owner, UUID viewer, ScrapArea area) {
        ScrapTiles tiles = map.knownTiles(owner, area);
        Function<UUID, String> teams = MarkerRules.teams(server);
        List<Stroke> strokes = new ArrayList<>();
        int points = 0;
        if (JournalModules.enabled(JournalModule.DRAWING)) {
            for (Stroke stroke : StrokeStorage.get(server).all()) {
                if (strokes.size() == ScrapSnapshot.MAX_STROKES) break;
                if (!stroke.dim().equals(area.dimension()) || points + stroke.points() > ScrapSnapshot.MAX_POINTS || !crosses(stroke, area) || !MarkerRules.canSee(stroke.owner(), stroke.visibility(), stroke.journal(), viewer, teams)) {
                    continue;
                }
                points += stroke.points();
                strokes.add(stroke);
            }
        }
        List<Marker> markers = new ArrayList<>();
        for (Marker marker : MarkerStorage.get(server).all()) {
            if (markers.size() == ScrapSnapshot.MAX_MARKERS) break;
            if (marker.dim().equals(area.dimension()) && area.contains(marker.x(), marker.z()) && JournalModules.enabled(marker.module()) && MarkerRules.canSee(marker, viewer, teams)) {
                markers.add(marker);
            }
        }
        return new ScrapSnapshot(area, tiles.palette(), tiles.tiles(), strokes, markers);
    }

    private static boolean crosses(Stroke stroke, ScrapArea area) {
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (int i = 0; i < stroke.points(); i++) {
            minX = Math.min(minX, stroke.x()[i]);
            minZ = Math.min(minZ, stroke.z()[i]);
            maxX = Math.max(maxX, stroke.x()[i]);
            maxZ = Math.max(maxZ, stroke.z()[i]);
        }
        return area.touches(minX - LINE_MARGIN_BLOCKS, minZ - LINE_MARGIN_BLOCKS, maxX + LINE_MARGIN_BLOCKS, maxZ + LINE_MARGIN_BLOCKS);
    }
}
