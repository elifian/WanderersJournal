package dev.elifian.journal.common.map;

import dev.elifian.journal.common.network.c2s.BiomeRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.RegionRequestC2SPacket;
import it.unimi.dsi.fastutil.longs.Long2ShortLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

final class PlayerState {

    private static final int MAX_QUEUED_BIOMES = 32;

    record PendingRegion(ResourceKey<Level> dimension, RegionPos region) {
    }

    final UUID player;
    final String personal;
    @Nullable String owner;
    @Nullable UUID book;
    @Nullable String own;
    List<String> heard = List.of();
    long nextHearing;
    boolean journal;
    boolean journalStale = true;
    long nextOwnerCheck;
    long nextPass;
    final Set<PendingRegion> regions = new LinkedHashSet<>();
    final Map<ResourceKey<Level>, Long2ShortLinkedOpenHashMap> chunks = new HashMap<>();
    final Object2IntOpenHashMap<ResourceKey<Level>> palettesSent = new Object2IntOpenHashMap<>();
    final ArrayDeque<BiomeRequestC2SPacket> biomes = new ArrayDeque<>();

    PlayerState(UUID player) {
        this.player = player;
        personal = MapOwners.personal(player);
    }

    boolean hearing() {
        return !heard.isEmpty();
    }

    void queue(ResourceKey<Level> dimension, int chunkX, int chunkZ, short tile) {
        chunks.computeIfAbsent(dimension, key -> new Long2ShortLinkedOpenHashMap()).put(ChunkPos.asLong(chunkX, chunkZ), tile);
    }

    void queueRegions(RegionRequestC2SPacket request) {
        for (RegionPos region : request.regions()) {
            if (regions.size() >= MapSync.MAX_QUEUED_REGIONS) return;
            regions.add(new PendingRegion(request.dimension(), region));
        }
    }

    void queueBiome(BiomeRequestC2SPacket request) {
        if (biomes.size() < MAX_QUEUED_BIOMES) biomes.add(request);
    }
}
