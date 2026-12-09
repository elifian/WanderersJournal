package dev.elifian.journal.common.map;

import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.BiomeRequestC2SPacket;
import dev.elifian.journal.common.network.s2c.BiomeAnswerS2CPacket;
import dev.elifian.journal.common.network.s2c.ChunkUpdateS2CPacket;
import dev.elifian.journal.common.network.s2c.MapResetS2CPacket;
import dev.elifian.journal.common.network.s2c.PaletteSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.RegionSyncS2CPacket;
import dev.elifian.journal.common.scrap.ScrapArea;
import dev.elifian.journal.common.scrap.ScrapService;
import it.unimi.dsi.fastutil.longs.Long2ShortLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ShortMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

final class MapSync {

    static final int MAX_QUEUED_REGIONS = 128;
    private static final int CHUNK_PACKETS_PER_TICK = 2;
    private static final int BIOMES_PER_TICK = 4;

    private final MinecraftServer server;
    private final MapStorage storage;
    private final Map<UUID, PlayerState> states;

    MapSync(MinecraftServer server, MapStorage storage, Map<UUID, PlayerState> states) {
        this.server = server;
        this.storage = storage;
        this.states = states;
    }

    void reset(ServerPlayer player, PlayerState state) {
        state.regions.clear();
        state.chunks.clear();
        NetworkProtocol.send(player, new MapResetS2CPacket());
    }

    void learned(String owner, ResourceKey<Level> dimension, int chunkX, int chunkZ, short tile) {
        ScrapService.explored(server, owner, dimension, chunkX, chunkZ);
        if (tile == 0) return;
        for (PlayerState state : states.values()) {
            boolean shared = state.heard.contains(owner) && (storage.knowledge().knows(state.own, dimension, chunkX, chunkZ) || reaches(state, dimension, chunkX, chunkZ));
            if (owner.equals(state.own) || shared) state.queue(dimension, chunkX, chunkZ, tile);
        }
    }

    void visited(PlayerState state, ResourceKey<Level> dimension, int chunkX, int chunkZ, short tile) {
        if (tile != 0 && state.hearing()) state.queue(dimension, chunkX, chunkZ, tile);
    }

    void forgotten(String owner, ScrapArea area) {
        for (PlayerState state : states.values()) {
            if (!owner.equals(state.owner) && !state.heard.contains(owner)) continue;
            Long2ShortLinkedOpenHashMap queued = state.chunks.get(area.dimension());
            if (queued != null) {
                LongIterator chunks = queued.keySet().iterator();
                while (chunks.hasNext()) {
                    long chunk = chunks.nextLong();
                    int chunkX = ChunkPos.getX(chunk);
                    int chunkZ = ChunkPos.getZ(chunk);
                    if (chunkX >= area.minChunkX() && chunkX <= area.maxChunkX() && chunkZ >= area.minChunkZ() && chunkZ <= area.maxChunkZ()) {
                        chunks.remove();
                    }
                }
            }
            for (int regionZ = area.minChunkZ() >> RegionPos.SHIFT; regionZ <= area.maxChunkZ() >> RegionPos.SHIFT; regionZ++) {
                for (int regionX = area.minChunkX() >> RegionPos.SHIFT; regionX <= area.maxChunkX() >> RegionPos.SHIFT; regionX++) {
                    state.regions.add(new PlayerState.PendingRegion(area.dimension(), new RegionPos(regionX, regionZ)));
                }
            }
        }
    }

    void queueChanged(ResourceKey<Level> dimension, int chunkX, int chunkZ, short tile) {
        for (PlayerState state : states.values()) {
            if (state.own != null && shows(state, dimension, chunkX, chunkZ)) {
                state.queue(dimension, chunkX, chunkZ, tile);
            }
        }
    }

    void flush(List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            PlayerState state = states.get(player.getUUID());
            if (state == null || state.owner == null) continue;
            sendRegions(player, state);
            sendChunks(player, state);
            sendBiomes(player, state);
        }
    }

    private void sendBiomes(ServerPlayer player, PlayerState state) {
        for (int sent = 0; sent < BIOMES_PER_TICK && !state.biomes.isEmpty(); sent++) {
            BiomeRequestC2SPacket request = state.biomes.poll();
            ServerLevel level = player.server.getLevel(request.dimension());
            if (level == null) continue;
            Optional<ResourceLocation> biome = shows(state, request.dimension(), request.chunkX(), request.chunkZ()) ? BiomeSampler.surface(level, request.chunkX(), request.chunkZ()) : Optional.empty();
            NetworkProtocol.send(player, new BiomeAnswerS2CPacket(request.dimension(), request.chunkX(), request.chunkZ(), biome));
        }
    }

    private void sendRegions(ServerPlayer player, PlayerState state) {
        Iterator<PlayerState.PendingRegion> pending = state.regions.iterator();
        for (int sent = 0; sent < ServerMapSettings.current().regionsPerTick() && pending.hasNext(); sent++) {
            PlayerState.PendingRegion request = pending.next();
            pending.remove();
            syncPalette(player, state, request.dimension());
            NetworkProtocol.send(player, region(player, state, request));
        }
    }

    private RegionSyncS2CPacket region(ServerPlayer player, PlayerState state, PlayerState.PendingRegion request) {
        ResourceKey<Level> dimension = request.dimension();
        int regionX = request.region().x();
        int regionZ = request.region().z();
        TileRegion tiles = storage.dimension(dimension).region(regionX, regionZ);
        long[] seen = storage.knowledge().region(state.own, dimension, regionX, regionZ).bits.clone();
        long[] heard = new long[seen.length];
        for (String owner : state.heard) {
            long[] known = storage.knowledge().region(owner, dimension, regionX, regionZ).bits;
            for (int word = 0; word < heard.length; word++) heard[word] |= known[word] & ~seen[word];
        }
        short[] masked = new short[RegionPos.CHUNKS];
        for (int i = 0; i < masked.length; i++) {
            if (RegionPos.has(heard, i) && !reaches(player, dimension, RegionPos.chunkX(regionX, i), RegionPos.chunkZ(regionZ, i))) {
                RegionPos.clear(heard, i);
            }
            if (RegionPos.has(seen, i) || RegionPos.has(heard, i)) masked[i] = tiles.tiles[i];
        }
        return new RegionSyncS2CPacket(dimension, request.region(), masked, seen, heard);
    }

    private void sendChunks(ServerPlayer player, PlayerState state) {
        if (state.chunks.isEmpty()) return;
        for (int packets = 0; packets < CHUNK_PACKETS_PER_TICK && !state.chunks.isEmpty(); packets++) {
            Map.Entry<ResourceKey<Level>, Long2ShortLinkedOpenHashMap> first = state.chunks.entrySet().iterator().next();
            ResourceKey<Level> dimension = first.getKey();
            Long2ShortLinkedOpenHashMap queued = first.getValue();
            List<ChunkUpdateS2CPacket.Entry> entries = new ArrayList<>(Math.min(queued.size(), ChunkUpdateS2CPacket.MAX_ENTRIES));
            ObjectIterator<Long2ShortMap.Entry> iterator = queued.long2ShortEntrySet().fastIterator();
            while (iterator.hasNext() && entries.size() < ChunkUpdateS2CPacket.MAX_ENTRIES) {
                Long2ShortMap.Entry entry = iterator.next();
                int chunkX = ChunkPos.getX(entry.getLongKey());
                int chunkZ = ChunkPos.getZ(entry.getLongKey());
                boolean heard = state.hearing() && !storage.knowledge().knows(state.own, dimension, chunkX, chunkZ);
                entries.add(new ChunkUpdateS2CPacket.Entry(chunkX, chunkZ, entry.getShortValue(), heard));
                iterator.remove();
            }
            if (queued.isEmpty()) state.chunks.remove(dimension);
            syncPalette(player, state, dimension);
            NetworkProtocol.send(player, new ChunkUpdateS2CPacket(dimension, entries));
        }
    }

    private boolean shows(PlayerState state, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        Knowledge knowledge = storage.knowledge();
        if (knowledge.knows(state.own, dimension, chunkX, chunkZ)) return true;
        for (String owner : state.heard) {
            if (knowledge.knows(owner, dimension, chunkX, chunkZ)) return reaches(state, dimension, chunkX, chunkZ);
        }
        return false;
    }

    private boolean reaches(PlayerState state, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        return SharingSettings.current().radius() == 0 || reaches(server.getPlayerList().getPlayer(state.player), dimension, chunkX, chunkZ);
    }

    private static boolean reaches(@Nullable ServerPlayer player, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        int radius = SharingSettings.current().radius();
        if (radius == 0) return true;
        if (player == null || player.level().dimension() != dimension) return false;
        ChunkPos center = player.chunkPosition();
        return Math.abs(chunkX - center.x) <= radius && Math.abs(chunkZ - center.z) <= radius;
    }

    private void syncPalette(ServerPlayer player, PlayerState state, ResourceKey<Level> dimension) {
        DimensionPalette palette = storage.dimension(dimension).palette();
        int start = state.palettesSent.getInt(dimension);
        if (palette.size() <= start) return;
        state.palettesSent.put(dimension, palette.size());
        NetworkProtocol.send(player, new PaletteSyncS2CPacket(dimension, start, List.copyOf(palette.ids().subList(start, palette.size()))));
    }
}
