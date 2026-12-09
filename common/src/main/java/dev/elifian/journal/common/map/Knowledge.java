package dev.elifian.journal.common.map;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

final class Knowledge {

    record RegionRef(ResourceKey<Level> dimension, RegionPos region) {
    }

    private final MapFiles files;
    private final Map<String, Map<ResourceKey<Level>, Long2ObjectOpenHashMap<KnowledgeRegion>>> owners = new HashMap<>();
    private long clock;

    Knowledge(MapFiles files) {
        this.files = files;
    }

    KnowledgeRegion region(String owner, ResourceKey<Level> dimension, int regionX, int regionZ) {
        Long2ObjectOpenHashMap<KnowledgeRegion> regions = owners.computeIfAbsent(owner,
                key -> new HashMap<>()).computeIfAbsent(dimension, key -> new Long2ObjectOpenHashMap<>());
        long key = ChunkPos.asLong(regionX, regionZ);
        KnowledgeRegion region = regions.get(key);
        if (region == null) {
            region = new KnowledgeRegion();
            long[] stored = files.read(files.knowledge(owner, dimension, regionX, regionZ), Knowledge::readBits);
            if (stored != null) System.arraycopy(stored, 0, region.bits, 0, stored.length);
            regions.put(key, region);
        }
        region.usedAt = clock;
        return region;
    }

    boolean knows(String owner, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        return region(owner, dimension, chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT).has(RegionPos.index(chunkX, chunkZ));
    }

    List<RegionRef> regionsOf(String owner) {
        Set<RegionRef> refs = new HashSet<>();
        Path directory = files.ownerDirectory(owner);
        for (Path file : files.regionFiles(directory)) {
            RegionPos region = files.regionOf(file);
            if (region != null) refs.add(new RegionRef(files.dimensionOf(directory, file), region));
        }
        Map<ResourceKey<Level>, Long2ObjectOpenHashMap<KnowledgeRegion>> cached = owners.get(owner);
        if (cached != null) {
            for (Map.Entry<ResourceKey<Level>, Long2ObjectOpenHashMap<KnowledgeRegion>> entry : cached.entrySet()) {
                for (long key : entry.getValue().keySet()) {
                    refs.add(new RegionRef(entry.getKey(), new RegionPos((int) key, (int) (key >> 32))));
                }
            }
        }
        return new ArrayList<>(refs);
    }

    void tick(long clock) {
        this.clock = clock;
    }

    void save() {
        for (Map.Entry<String, Map<ResourceKey<Level>, Long2ObjectOpenHashMap<KnowledgeRegion>>> owner : owners.entrySet()) {
            for (Map.Entry<ResourceKey<Level>, Long2ObjectOpenHashMap<KnowledgeRegion>> dimension : owner.getValue().entrySet()) {
                for (Long2ObjectMap.Entry<KnowledgeRegion> entry : dimension.getValue().long2ObjectEntrySet()) {
                    KnowledgeRegion region = entry.getValue();
                    if (!region.dirty) continue;
                    region.dirty = false;
                    long[] snapshot = region.bits.clone();
                    long key = entry.getLongKey();
                    files.write(files.knowledge(owner.getKey(), dimension.getKey(), (int) key, (int) (key >> 32)), out -> {
                        for (long word : snapshot) out.writeLong(word);
                    });
                }
            }
        }
    }

    void evict(long idleTicks) {
        for (Map<ResourceKey<Level>, Long2ObjectOpenHashMap<KnowledgeRegion>> dimensions : owners.values()) {
            for (Long2ObjectOpenHashMap<KnowledgeRegion> regions : dimensions.values()) {
                regions.values().removeIf(region -> !region.dirty && clock - region.usedAt > idleTicks);
            }
            dimensions.values().removeIf(Long2ObjectOpenHashMap::isEmpty);
        }
        owners.values().removeIf(Map::isEmpty);
    }

    private static long[] readBits(DataInputStream in, int version) throws IOException {
        long[] bits = new long[RegionPos.WORDS];
        for (int i = 0; i < bits.length; i++) bits[i] = in.readLong();
        return bits;
    }
}
