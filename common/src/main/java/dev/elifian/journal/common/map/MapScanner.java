package dev.elifian.journal.common.map;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.TileListener;
import it.unimi.dsi.fastutil.longs.LongIterator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.platform.Services;
//$$ import java.util.function.Supplier;
//$$ import net.minecraft.core.registries.BuiltInRegistries;
//#endif
//#if MC < 26.1
import java.util.Comparator;
//#endif

public final class MapScanner {

    private static final long EPOCH_MINUTES = 28_000_000L;
//#if MC >= 26.1
    //$$ private static Supplier<TicketType> revealTicket;
//#else
    private static final TicketType<ChunkPos> REVEAL_TICKET = TicketType.create("wanderers_journal_reveal", Comparator.comparingLong(ChunkPos::toLong));
//#endif
    private static final int REVEAL_LOADING = 64;
    private static final int REVEAL_KNOWN_PER_TICK = 1024;

    private record ForcedChunk(ResourceKey<Level> dimension, long chunk) {
    }

    private record Reveal(RevealJob job, IntConsumer finished) {
    }

    private final MinecraftServer server;
    private final MapStorage storage;
    private final MapSync sync;
    private final Map<UUID, PlayerState> states;
    private final Set<ForcedChunk> forced = new LinkedHashSet<>();
    private final Map<UUID, Reveal> reveals = new HashMap<>();

    MapScanner(MinecraftServer server, MapStorage storage, MapSync sync, Map<UUID, PlayerState> states) {
        this.server = server;
        this.storage = storage;
        this.sync = sync;
        this.states = states;
    }

    public static void rescan(ServerLevel level, ChunkPos chunk) {
        MapServer map = MapServer.current();
        if (map != null) map.scanner().force(level, chunk);
    }

    void force(ServerLevel level, ChunkPos chunk) {
        if (ServerMapSettings.current().ignoredDimensions().contains(level.dimension().location())) return;
        if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null) return;
        forced.add(new ForcedChunk(level.dimension(), chunk.toLong()));
    }

    public static int minute() {
        return (int) (System.currentTimeMillis() / 60_000L - EPOCH_MINUTES);
    }

    void tick(List<ServerPlayer> players, long tick) {
        int minute = minute();
        int budget = drainForced(ServerMapSettings.current().chunksPerTick(), minute);
        int size = players.size();
        for (int i = 0; i < size; i++) {
            ServerPlayer player = players.get((int) ((tick + i) % size));
            PlayerState state = states.get(player.getUUID());
            if (state == null || state.owner == null || tick < state.nextPass) continue;
            budget = scanAround(player, state, tick, minute, budget);
        }
        revealStep(budget, minute);
    }

    int reveal(ServerPlayer player, int radius, IntConsumer finished) {
        cancelReveal(player.getUUID());
//#if MC >= 26.1
        //$$ RevealJob job = new RevealJob(player.level(), player.chunkPosition(), radius);
//#else
        RevealJob job = new RevealJob(player.serverLevel(), player.chunkPosition(), radius);
//#endif
        reveals.put(player.getUUID(), new Reveal(job, finished));
        return job.size();
    }

    void cancelReveal(UUID player) {
        Reveal reveal = reveals.remove(player);
        if (reveal == null) return;
        ServerChunkCache source = reveal.job().level.getChunkSource();
        LongIterator loading = reveal.job().loading.iterator();
        while (loading.hasNext()) {
            ChunkPos pos = new ChunkPos(loading.nextLong());
//#if MC >= 26.1
            //$$ source.removeTicketWithRadius(revealTicket.get(), pos, 0);
//#else
            source.removeRegionTicket(REVEAL_TICKET, pos, 0, pos);
//#endif
        }
    }

    private void revealStep(int budget, int minute) {
        Iterator<Map.Entry<UUID, Reveal>> reveals = this.reveals.entrySet().iterator();
        while (reveals.hasNext()) {
            Map.Entry<UUID, Reveal> entry = reveals.next();
            PlayerState state = states.get(entry.getKey());
            if (state == null || state.owner == null) continue;
            RevealJob job = entry.getValue().job();
            budget = revealStep(job, state, budget, minute);
            if (!job.done()) continue;
            reveals.remove();
            entry.getValue().finished().accept(job.revealed);
        }
    }

    private int revealStep(RevealJob job, PlayerState state, int budget, int minute) {
        ServerChunkCache source = job.level.getChunkSource();
        LongIterator loading = job.loading.iterator();
        while (budget > 0 && loading.hasNext()) {
            long packed = loading.nextLong();
            LevelChunk chunk = source.getChunkNow(ChunkPos.getX(packed), ChunkPos.getZ(packed));
            if (chunk == null) continue;
            scan(job.level, chunk, minute);
            budget--;
            revealed(job, state, chunk.getPos().x, chunk.getPos().z);
//#if MC >= 26.1
            //$$ source.removeTicketWithRadius(revealTicket.get(), chunk.getPos(), 0);
//#else
            source.removeRegionTicket(REVEAL_TICKET, chunk.getPos(), 0, chunk.getPos());
//#endif
            loading.remove();
        }
        ServerMapSettings settings = ServerMapSettings.current();
        DimensionMap map = storage.dimension(job.level.dimension());
        int known = 0;
        while (job.hasNext() && job.loading.size() < REVEAL_LOADING && known < REVEAL_KNOWN_PER_TICK) {
            long packed = job.next();
            int chunkX = ChunkPos.getX(packed);
            int chunkZ = ChunkPos.getZ(packed);
            if (SubLevelPlots.contains(job.level, chunkX, chunkZ)) continue;
            int scannedAt = map.region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT).scanned[RegionPos.index(chunkX, chunkZ)];
            if (scannedAt != 0 && minute - scannedAt < settings.rescanMinutes()) {
                revealed(job, state, chunkX, chunkZ);
                known++;
                continue;
            }
            LevelChunk chunk = source.getChunkNow(chunkX, chunkZ);
            if (chunk != null && budget > 0) {
                scan(job.level, chunk, minute);
                budget--;
                revealed(job, state, chunkX, chunkZ);
                continue;
            }
            ChunkPos pos = new ChunkPos(chunkX, chunkZ);
//#if MC >= 26.1
            //$$ source.addTicketWithRadius(revealTicket.get(), pos, 0);
//#else
            source.addRegionTicket(REVEAL_TICKET, pos, 0, pos);
//#endif
            job.loading.add(packed);
        }
        return budget;
    }

    private void revealed(RevealJob job, PlayerState state, int chunkX, int chunkZ) {
        TileRegion tiles = storage.dimension(job.level.dimension()).region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
        learn(state, job.level, chunkX, chunkZ, tiles.tiles[RegionPos.index(chunkX, chunkZ)]);
        job.revealed++;
    }

    private int drainForced(int budget, int minute) {
        Iterator<ForcedChunk> iterator = forced.iterator();
        while (budget > 0 && iterator.hasNext()) {
            ForcedChunk next = iterator.next();
            iterator.remove();
            ServerLevel level = server.getLevel(next.dimension());
            if (level == null) continue;
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(next.chunk()), ChunkPos.getZ(next.chunk()));
            if (chunk == null || SubLevelPlots.contains(level, chunk.getPos().x, chunk.getPos().z)) continue;
            scan(level, chunk, minute);
            budget--;
        }
        return budget;
    }

    private int scanAround(ServerPlayer player, PlayerState state, long tick, int minute, int budget) {
        ServerMapSettings settings = ServerMapSettings.current();
        state.nextPass = tick + settings.scanIntervalTicks();
        if (settings.requireJournal() && !state.journal) return budget;
//#if MC >= 26.1
        //$$ ServerLevel level = player.level();
//#else
        ServerLevel level = player.serverLevel();
//#endif
        if (settings.ignoredDimensions().contains(level.dimension().location())) return budget;
        ChunkPos center = player.chunkPosition();
        if (SubLevelPlots.contains(level, center.x, center.z)) return budget;
        ResourceKey<Level> dimension = level.dimension();
        ServerChunkCache source = level.getChunkSource();
        DimensionMap map = storage.dimension(dimension);
        Knowledge knowledge = storage.knowledge();
        boolean mirror = state.owner.startsWith(MapOwners.TEAM_PREFIX);
        long loadedRegion = Long.MIN_VALUE;
        TileRegion tiles = null;
        KnowledgeRegion known = null;
        KnowledgeRegion personal = null;
        boolean backlog = false;
        for (int packed : ChunkSpiral.offsets(settings.scanRadius())) {
            int chunkX = center.x + ChunkSpiral.dx(packed);
            int chunkZ = center.z + ChunkSpiral.dz(packed);
            LevelChunk chunk = source.getChunkNow(chunkX, chunkZ);
            if (chunk == null) continue;
            int regionX = chunkX >> RegionPos.SHIFT;
            int regionZ = chunkZ >> RegionPos.SHIFT;
            long regionKey = ChunkPos.asLong(regionX, regionZ);
            if (regionKey != loadedRegion) {
                loadedRegion = regionKey;
                tiles = map.region(regionX, regionZ);
                known = knowledge.region(state.owner, dimension, regionX, regionZ);
                personal = mirror ? knowledge.region(state.personal, dimension, regionX, regionZ) : null;
            }
            int index = RegionPos.index(chunkX, chunkZ);
            int scannedAt = tiles.scanned[index];
            if (scannedAt == 0 || minute - scannedAt >= settings.rescanMinutes()) {
                if (SubLevelPlots.contains(level, chunkX, chunkZ)) continue;
                if (budget > 0) {
                    scan(level, chunk, minute);
                    budget--;
                } else {
                    backlog = true;
                }
            }
            short tile = tiles.tiles[index];
            if (tile == 0 && tiles.scanned[index] == 0) continue;
            boolean visited = personal != null && personal.add(index);
            if (known.add(index)) sync.learned(state.owner, dimension, chunkX, chunkZ, tile);
            else if (visited) sync.visited(state, dimension, chunkX, chunkZ, tile);
        }
        if (backlog) state.nextPass = tick + 1;
        return budget;
    }

    boolean explore(PlayerState state, ServerLevel level, int chunkX, int chunkZ) {
        ServerMapSettings settings = ServerMapSettings.current();
        if (settings.ignoredDimensions().contains(level.dimension().location()) || SubLevelPlots.contains(level, chunkX, chunkZ)) {
            return false;
        }
        TileRegion region = storage.dimension(level.dimension()).region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
        int index = RegionPos.index(chunkX, chunkZ);
        int minute = minute();
        int scannedAt = region.scanned[index];
        if (scannedAt == 0 || minute - scannedAt >= settings.rescanMinutes()) {
            scan(level, level.getChunk(chunkX, chunkZ), minute);
        }
        return learn(state, level, chunkX, chunkZ, region.tiles[index]);
    }

    private void scan(ServerLevel level, LevelChunk chunk, int minute) {
        ChunkPos pos = chunk.getPos();
        DimensionMap map = storage.dimension(level.dimension());
        TileRegion region = map.region(pos.x >> RegionPos.SHIFT, pos.z >> RegionPos.SHIFT);
        ResourceLocation tile = ChunkClassifier.classify(level, chunk);
        short id = tile == null ? 0 : map.palette().indexOf(tile);
        setTile(level, region, pos.x, pos.z, id);
        region.scanned[RegionPos.index(pos.x, pos.z)] = minute;
        region.dirty = true;
    }

    void setTile(ServerLevel level, TileRegion region, int chunkX, int chunkZ, short tile) {
        int index = RegionPos.index(chunkX, chunkZ);
        short previous = region.tiles[index];
        if (previous == tile) return;
        boolean stored = previous != 0 || region.scanned[index] != 0;
        region.tiles[index] = tile;
        region.dirty = true;
        sync.queueChanged(level.dimension(), chunkX, chunkZ, tile);
        List<TileListener> listeners = JournalApi.tileListeners();
        if (listeners.isEmpty()) return;
        List<ResourceLocation> ids = storage.dimension(level.dimension()).palette().ids();
        ChunkPos chunk = new ChunkPos(chunkX, chunkZ);
        for (TileListener listener : listeners) {
            listener.changed(level, chunk, stored ? ids.get(previous) : null, ids.get(tile));
        }
    }

    boolean learn(PlayerState state, ServerLevel level, int chunkX, int chunkZ, short tile) {
        ResourceKey<Level> dimension = level.dimension();
        int index = RegionPos.index(chunkX, chunkZ);
        int regionX = chunkX >> RegionPos.SHIFT;
        int regionZ = chunkZ >> RegionPos.SHIFT;
        boolean visited = state.owner.startsWith(MapOwners.TEAM_PREFIX) && storage.knowledge().region(state.personal, dimension, regionX, regionZ).add(index);
        if (storage.knowledge().region(state.owner, dimension, regionX, regionZ).add(index)) {
            sync.learned(state.owner, dimension, chunkX, chunkZ, tile);
            return true;
        }
        if (visited) sync.visited(state, dimension, chunkX, chunkZ, tile);
        return false;
    }

//#if MC >= 26.1
    //$$ public static void register() {
        //$$ revealTicket = Services.REGISTRY.register(BuiltInRegistries.TICKET_TYPE, "reveal", () -> new TicketType(0L, TicketType.FLAG_LOADING));
    //$$ }
//#endif
}
