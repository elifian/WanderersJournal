package dev.elifian.journal.common.map;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.MapSharing;
import dev.elifian.journal.common.data.JournalDataSync;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.marker.MarkerService;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.c2s.BiomeRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.BiomeSearchC2SPacket;
import dev.elifian.journal.common.network.c2s.RegionRequestC2SPacket;
import dev.elifian.journal.common.scrap.ScrapArea;
import dev.elifian.journal.common.scrap.ScrapSnapshot;
import dev.elifian.journal.common.scrap.ScrapTiles;
import dev.elifian.journal.common.stroke.StrokeService;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

public final class MapServer {

    private static final int OWNER_CHECK_TICKS = 40;
    private static final int MERGE_REGIONS_PER_TICK = 4;

    private static @Nullable MapServer current;

    private record MergeJob(String from, String to, Iterator<Knowledge.RegionRef> regions) {
    }

    private final MinecraftServer server;
    private final MapStorage storage;
    private final Map<UUID, PlayerState> states = new HashMap<>();
    private final MapSync sync;
    private final MapScanner scanner;
    private final ArrayDeque<MergeJob> merges = new ArrayDeque<>();
    private final Map<UUID, BiomeSearchJob> searches = new HashMap<>();
    private boolean hearsay = JournalModules.enabled(JournalModule.HEARSAY);

    private MapServer(MinecraftServer server) {
        this.server = server;
        storage = new MapStorage(MapFiles.worldRoot(server));
        sync = new MapSync(server, storage, states);
        scanner = new MapScanner(server, storage, sync, states);
    }

    public static void start(MinecraftServer server) {
        current = new MapServer(server);
    }

    public static void stop() {
        if (current == null) return;
        current.storage.close();
        current = null;
    }

    public static @Nullable MapServer current() {
        return current;
    }

    public static void saveDirty() {
        if (current != null) current.storage.save();
    }

    public static void tick() {
        if (current != null) current.run();
    }

    public static void logout(ServerPlayer player) {
        if (current == null) return;
        current.states.remove(player.getUUID());
        current.searches.remove(player.getUUID());
        current.scanner.cancelReveal(player.getUUID());
    }

    public static void opened(ServerPlayer player, UUID book) {
        if (current == null) return;
        JournalBooks.get(current.server).open(player.getUUID(), book);
        PlayerState state = current.states.get(player.getUUID());
        if (state != null) state.nextOwnerCheck = 0;
    }

    public static Optional<UUID> book(UUID player) {
        PlayerState state = current == null ? null : current.states.get(player);
        return state == null ? Optional.empty() : Optional.ofNullable(state.book);
    }

    public static void request(ServerPlayer player, RegionRequestC2SPacket request) {
        if (current == null) return;
        PlayerState state = current.states.get(player.getUUID());
        if (state != null && current.server.getLevel(request.dimension()) != null) state.queueRegions(request);
    }

    public static void request(ServerPlayer player, BiomeRequestC2SPacket request) {
        if (current == null) return;
        PlayerState state = current.states.get(player.getUUID());
        if (state != null) state.queueBiome(request);
    }

    public static void search(ServerPlayer player, BiomeSearchC2SPacket search) {
        if (current == null) return;
        current.searches.remove(player.getUUID());
        PlayerState state = current.states.get(player.getUUID());
        ServerLevel level = player.server.getLevel(search.dimension());
        if (state == null || state.owner == null || level == null || search.biomes().isEmpty()) return;
        Set<ResourceKey<Biome>> biomes = search.biomes().stream().map(id -> ResourceKey.create(Registries.BIOME, id)).collect(Collectors.toSet());
        RegionPos origin = RegionPos.ofChunk(SectionPos.blockToSectionCoord(player.getBlockX()), SectionPos.blockToSectionCoord(player.getBlockZ()));
        Comparator<RegionPos> nearest = Comparator.comparingLong(region -> (long) (region.x() - origin.x()) * (region.x() - origin.x()) + (long) (region.z() - origin.z()) * (region.z() - origin.z()));
        Iterator<RegionPos> regions = current.storage.knowledge()
                .regionsOf(state.owner)
                .stream()
                .filter(ref -> ref.dimension().equals(level.dimension()))
                .map(Knowledge.RegionRef::region)
                .sorted(nearest)
                .iterator();
        current.searches.put(player.getUUID(), new BiomeSearchJob(search.search(), level, state.owner, biomes, regions));
    }

    public boolean share(String source, ServerPlayer reader) {
        PlayerState state = states.get(reader.getUUID());
        if (state == null || state.owner == null || state.owner.equals(source)) return false;
        merges.add(new MergeJob(source, state.owner, storage.knowledge().regionsOf(source).iterator()));
        return true;
    }

    public @Nullable String owner(ServerPlayer player) {
        PlayerState state = states.get(player.getUUID());
        return state == null ? null : state.owner;
    }

    public @Nullable MapOwners.Kind reveal(ServerPlayer player, int radius, IntConsumer finished) {
        PlayerState state = states.get(player.getUUID());
        if (state == null || state.owner == null) return null;
        scanner.reveal(player, radius, finished);
        return MapOwners.kind(state.owner);
    }

    public boolean knows(String owner, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        return storage.knowledge().knows(owner, dimension, chunkX, chunkZ);
    }

    public boolean explored(ServerPlayer player, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        String owner = owner(player);
        return owner != null && knows(owner, dimension, chunkX, chunkZ);
    }

    public boolean explore(ServerPlayer player, ServerLevel level, int chunkX, int chunkZ) {
        PlayerState state = states.get(player.getUUID());
        return state != null && state.owner != null && scanner.explore(state, level, chunkX, chunkZ);
    }

    public @Nullable ResourceLocation tile(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        DimensionMap map = storage.dimension(dimension);
        TileRegion region = map.region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
        int index = RegionPos.index(chunkX, chunkZ);
        if (region.tiles[index] == 0 && region.scanned[index] == 0) return null;
        return map.palette().ids().get(region.tiles[index]);
    }

    public static void overrideTile(ServerLevel level, ChunkPos chunk, @Nullable ResourceLocation tile) {
        if (!TileOverrides.get(level).set(chunk, tile) || current == null) return;
        DimensionMap map = current.storage.dimension(level.dimension());
        TileRegion region = map.region(chunk.x >> RegionPos.SHIFT, chunk.z >> RegionPos.SHIFT);
        if (tile != null) {
            current.scanner.setTile(level, region, chunk.x, chunk.z, map.palette().indexOf(tile));
            return;
        }
        region.scanned[RegionPos.index(chunk.x, chunk.z)] = 0;
        region.dirty = true;
        current.scanner.force(level, chunk);
    }

    public static void inventoryChanged(Player player) {
        if (current == null || !(player instanceof ServerPlayer)) return;
        PlayerState state = current.states.get(player.getUUID());
        if (state != null) state.journalStale = true;
    }

    public void importChunk(ServerPlayer player, ServerLevel level, int chunkX, int chunkZ, ResourceLocation tile) {
        PlayerState state = states.get(player.getUUID());
        if (state == null || state.owner == null) return;
        DimensionMap map = storage.dimension(level.dimension());
        TileRegion region = map.region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
        short id = map.palette().indexOf(tile);
        scanner.setTile(level, region, chunkX, chunkZ, id);
        scanner.learn(state, level, chunkX, chunkZ, id);
    }

    public void importTile(ServerLevel level, int chunkX, int chunkZ, ResourceLocation tile) {
        DimensionMap map = storage.dimension(level.dimension());
        TileRegion region = map.region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
        int index = RegionPos.index(chunkX, chunkZ);
        if (region.tiles[index] != 0 || region.scanned[index] != 0) return;
        scanner.setTile(level, region, chunkX, chunkZ, map.palette().indexOf(tile));
    }

    public void importKnowledge(ServerPlayer player, ServerLevel level, int chunkX, int chunkZ, @Nullable ResourceLocation tile) {
        PlayerState state = states.get(player.getUUID());
        if (state == null || state.owner == null) return;
        DimensionMap map = storage.dimension(level.dimension());
        TileRegion region = map.region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
        int index = RegionPos.index(chunkX, chunkZ);
        if (tile != null && region.scanned[index] == 0) {
            scanner.setTile(level, region, chunkX, chunkZ, map.palette().indexOf(tile));
        }
        scanner.learn(state, level, chunkX, chunkZ, region.tiles[index]);
    }

    public ScrapTiles knownTiles(String owner, ScrapArea area) {
        DimensionMap map = storage.dimension(area.dimension());
        List<ResourceLocation> ids = map.palette().ids();
        List<ResourceLocation> palette = new ArrayList<>(List.of(DimensionPalette.UNKNOWN));
        short[] renumbered = new short[ids.size()];
        int columns = ScrapSnapshot.columns(area);
        int rows = ScrapSnapshot.rows(area);
        short[] tiles = new short[columns * rows];
        for (int row = 0; row < rows; row++) {
            int chunkZ = area.minChunkZ() - 1 + row;
            for (int column = 0; column < columns; column++) {
                int chunkX = area.minChunkX() - 1 + column;
                if (!storage.knowledge().knows(owner, area.dimension(), chunkX, chunkZ)) continue;
                short tile = map.region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT).tiles[RegionPos.index(chunkX, chunkZ)];
                if (tile <= 0 || tile >= ids.size()) continue;
                if (renumbered[tile] == 0) {
                    if (palette.size() == ScrapSnapshot.MAX_PALETTE) continue;
                    renumbered[tile] = (short) palette.size();
                    palette.add(ids.get(tile));
                }
                tiles[row * columns + column] = renumbered[tile];
            }
        }
        return new ScrapTiles(palette, tiles);
    }

    public void forget(String owner, ScrapArea area) {
        Set<String> forgetting = new HashSet<>();
        forgetting.add(owner);
        boolean teamMap = owner.startsWith(MapOwners.TEAM_PREFIX);
        for (Map.Entry<UUID, String> member : storage.members().owners().entrySet()) {
            if (teamMap && owner.equals(member.getValue())) forgetting.add(MapOwners.personal(member.getKey()));
        }
        Knowledge knowledge = storage.knowledge();
        for (String forgetter : forgetting) {
            for (int chunkZ = area.minChunkZ(); chunkZ <= area.maxChunkZ(); chunkZ++) {
                for (int chunkX = area.minChunkX(); chunkX <= area.maxChunkX(); chunkX++) {
                    knowledge.region(forgetter, area.dimension(), chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT).remove(RegionPos.index(chunkX, chunkZ));
                }
            }
        }
        sync.forgotten(owner, area);
    }

    MapScanner scanner() {
        return scanner;
    }

    private void run() {
        long tick = server.getTickCount();
        storage.tick(tick);
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        boolean hearsayNow = JournalModules.enabled(JournalModule.HEARSAY);
        boolean hearsayToggled = hearsayNow != hearsay;
        hearsay = hearsayNow;
        for (ServerPlayer player : players) {
            PlayerState state = states.computeIfAbsent(player.getUUID(), PlayerState::new);
            if (state.journalStale) {
                state.journalStale = false;
                state.journal = player.getInventory().contains(JournalItems::isJournal);
                if (ServerMapSettings.current().knowledge() == KnowledgeMode.JOURNAL) state.nextOwnerCheck = tick;
            }
            if (tick >= state.nextOwnerCheck) refreshOwner(player, state, tick);
            if (hearsayToggled) {
                hear(player, state, tick);
                sync.reset(player, state);
            } else if (tick >= state.nextHearing && hear(player, state, tick)) {
                sync.reset(player, state);
            }
        }
        scanner.tick(players, tick);
        mergeStep();
        searchStep();
        sync.flush(players);
    }

    private void refreshOwner(ServerPlayer player, PlayerState state, long tick) {
        state.nextOwnerCheck = tick + OWNER_CHECK_TICKS;
        ServerMapSettings settings = ServerMapSettings.current();
        state.book = settings.knowledge() == KnowledgeMode.JOURNAL ? JournalBooks.get(server).held(player) : null;
        JournalDataSync.refresh(player);
        String owner = MapOwners.of(server, player, state.book);
        if (Objects.equals(owner, state.owner)) return;
        if (state.owner != null) sync.reset(player, state);
        else state.chunks.clear();
        state.owner = owner;
        String previous = owner == null ? null : storage.members().swap(player.getUUID(), owner);
        hear(player, state, tick);
        if (owner == null) return;
        if (settings.knowledge() == KnowledgeMode.JOURNAL) seed(player, state);
        boolean joinedTeam = settings.knowledge() == KnowledgeMode.TEAM && owner.startsWith(MapOwners.TEAM_PREFIX) && !owner.equals(previous);
        if (joinedTeam && settings.mergeOnJoin()) {
            merges.add(new MergeJob(state.personal, owner, storage.knowledge().regionsOf(state.personal).iterator()));
        }
    }

    private void seed(ServerPlayer player, PlayerState state) {
        if (!JournalBooks.get(server).seed(player.getUUID())) return;
        merges.add(new MergeJob(state.personal, state.owner, storage.knowledge().regionsOf(state.personal).iterator()));
        String team = MapOwners.teamOf(server, player.getUUID());
        if (team != null) merges.add(new MergeJob(team, state.owner, storage.knowledge().regionsOf(team).iterator()));
        MarkerService.file(server, player.getUUID(), state.book);
        StrokeService.file(server, player.getUUID(), state.book);
    }

    private boolean hear(ServerPlayer player, PlayerState state, long tick) {
        SharingSettings settings = SharingSettings.current();
        state.nextHearing = tick + settings.refreshTicks();
        boolean hearsay = state.owner != null && JournalModules.enabled(JournalModule.HEARSAY) && !state.owner.equals(MapOwners.SERVER);
        String own = hearsay && state.owner.startsWith(MapOwners.TEAM_PREFIX) ? state.personal : state.owner;
        boolean changed = state.own != null && !state.own.equals(own);
        state.own = own;
        state.heard = hearsay ? heard(player, state, settings) : List.of();
        return changed;
    }

    private List<String> heard(ServerPlayer player, PlayerState state, SharingSettings settings) {
        Set<String> others = new TreeSet<>();
        for (Map.Entry<UUID, String> member : storage.members().owners().entrySet()) {
            String owner = member.getValue();
            if (member.getKey().equals(state.player) || owner.equals(state.owner) || others.contains(owner)) continue;
            if (settings.scope() == SharingScope.EVERYONE || shares(member.getKey(), player)) others.add(owner);
        }
        List<String> heard = new ArrayList<>();
        if (!state.owner.equals(state.own)) heard.add(state.owner);
        others.stream().limit(settings.maxMaps()).forEach(heard::add);
        return heard;
    }

    private boolean shares(UUID from, ServerPlayer to) {
        for (MapSharing sharing : JournalApi.mapSharing()) if (sharing.shares(server, from, to)) return true;
        return false;
    }

    private void mergeStep() {
        for (int budget = MERGE_REGIONS_PER_TICK; budget > 0 && !merges.isEmpty(); budget--) {
            MergeJob job = merges.peek();
            if (job.regions().hasNext()) merge(job, job.regions().next());
            else merges.poll();
        }
    }

    private void searchStep() {
        if (!JournalModules.enabled(JournalModule.BESTIARY)) searches.clear();
        Iterator<Map.Entry<UUID, BiomeSearchJob>> jobs = searches.entrySet().iterator();
        while (jobs.hasNext()) {
            Map.Entry<UUID, BiomeSearchJob> job = jobs.next();
            ServerPlayer player = server.getPlayerList().getPlayer(job.getKey());
            if (player == null || job.getValue().step(player, storage.knowledge())) jobs.remove();
        }
    }

    private void merge(MergeJob job, Knowledge.RegionRef ref) {
        Knowledge knowledge = storage.knowledge();
        int regionX = ref.region().x();
        int regionZ = ref.region().z();
        KnowledgeRegion from = knowledge.region(job.from(), ref.dimension(), regionX, regionZ);
        KnowledgeRegion to = knowledge.region(job.to(), ref.dimension(), regionX, regionZ);
        TileRegion tiles = null;
        for (int word = 0; word < from.bits.length; word++) {
            long fresh = from.bits[word] & ~to.bits[word];
            if (fresh == 0) continue;
            to.bits[word] |= fresh;
            to.dirty = true;
            if (tiles == null) tiles = storage.dimension(ref.dimension()).region(regionX, regionZ);
            for (long remaining = fresh; remaining != 0; remaining &= remaining - 1) {
                int index = word << 6 | Long.numberOfTrailingZeros(remaining);
                sync.learned(job.to(), ref.dimension(), RegionPos.chunkX(regionX, index), RegionPos.chunkZ(regionZ, index), tiles.tiles[index]);
            }
        }
    }
}
