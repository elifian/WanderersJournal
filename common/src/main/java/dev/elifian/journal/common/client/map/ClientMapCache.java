package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.api.ClientMap;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.WorldWrap.Period;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.map.RegionPos;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.c2s.BiomeRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.RegionRequestC2SPacket;
import dev.elifian.journal.common.network.s2c.BiomeAnswerS2CPacket;
import dev.elifian.journal.common.network.s2c.ChunkUpdateS2CPacket;
import dev.elifian.journal.common.network.s2c.MapResetS2CPacket;
import dev.elifian.journal.common.network.s2c.PaletteSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.RegionSyncS2CPacket;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ClientMapCache {

    private static final int MAX_COPIES = 3;
    private static final int HOME_REGIONS = 2;
    private static final long RETRY_MILLIS = 5000L;
    private static final long REFRESH_MILLIS = 30000L;

    private static final Map<ResourceKey<Level>, DimensionCache> DIMENSIONS = new HashMap<>();
    /** Regions {@link #request} asks for, refilled each frame on the render thread; the packet gets its own copy. */
    private static final List<RegionPos> DUE = new ArrayList<>();
    private static ResourceKey<Level> current;
    private static long clock;
    private static long changes;
    private static long biomeAskedAt;

    public static final ClientMap API = new ClientMap() {
        @Override
        public @Nullable ResourceLocation tile(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
            DimensionCache cache = DIMENSIONS.get(dimension);
            if (cache == null) return null;
            Period period = JournalApi.worldWrap().period(dimension);
            short tile = ClientMapCache.tile(cache, wrapChunkX(period, chunkX), wrapChunkZ(period, chunkZ));
            return tile == 0 || tile >= cache.palette.size() ? null : cache.palette.get(tile);
        }

        @Override
        public boolean known(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
            return isKnown(dimension, chunkX, chunkZ);
        }

        @Override
        public boolean heard(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
            DimensionCache cache = DIMENSIONS.get(dimension);
            if (cache == null || !ClientModules.enabled(JournalModule.HEARSAY)) return false;
            Period period = JournalApi.worldWrap().period(dimension);
            int wrappedX = wrapChunkX(period, chunkX);
            int wrappedZ = wrapChunkZ(period, chunkZ);
            Region region = cache.regions.get(ChunkPos.asLong(wrappedX >> RegionPos.SHIFT, wrappedZ >> RegionPos.SHIFT));
            return region != null && region.heard(RegionPos.index(wrappedX, wrappedZ));
        }

        @Override
        public long revision() {
            return changes;
        }
    };

    private ClientMapCache() {
    }

    public static void onPalette(PaletteSyncS2CPacket sync) {
        DimensionCache cache = dimension(sync.dimension());
        if (sync.start() < cache.palette.size()) cache.palette.subList(sync.start(), cache.palette.size()).clear();
        cache.palette.addAll(sync.ids());
        cache.resolved = null;
        cache.paletteStamp = ++changes;
    }

    public static void onRegion(RegionSyncS2CPacket sync) {
        DimensionCache cache = dimension(sync.dimension());
        long key = ChunkPos.asLong(sync.region().x(), sync.region().z());
        Region region = cache.regions.get(key);
        if (region == null) {
            region = new Region();
            cache.regions.put(key, region);
        }
        // A refresh that repeats what the cache holds changes nothing, so it keeps the stamp and the revision.
        if (!region.holds(sync)) {
            region.tiles = sync.tiles();
            region.known = sync.known();
            region.heard = sync.heard();
            region.stamp = ++changes;
        }
        region.syncedAt = Util.getMillis();
        region.usedAt = clock;
        evict(cache);
    }

    public static void onChunks(ChunkUpdateS2CPacket update) {
        DimensionCache cache = DIMENSIONS.get(update.dimension());
        if (cache == null) return;
        for (ChunkUpdateS2CPacket.Entry entry : update.entries()) {
            Region region = cache.regions.get(ChunkPos.asLong(entry.chunkX() >> RegionPos.SHIFT, entry.chunkZ() >> RegionPos.SHIFT));
            if (region != null) {
                region.set(RegionPos.index(entry.chunkX(), entry.chunkZ()), entry.tile(), entry.heard());
            }
        }
    }

    public static void onReset(MapResetS2CPacket reset) {
        for (DimensionCache cache : DIMENSIONS.values()) {
            cache.regions.clear();
            cache.requested.clear();
            cache.biomes.clear();
        }
        changes++;
    }

    public static void enter(ResourceKey<Level> dimension) {
        if (dimension == current) return;
        current = dimension;
        for (Map.Entry<ResourceKey<Level>, DimensionCache> entry : DIMENSIONS.entrySet()) {
            if (entry.getKey() == current) continue;
            entry.getValue().regions.clear();
            entry.getValue().requested.clear();
            entry.getValue().biomes.clear();
        }
        changes++;
    }

    public static void clear() {
        DIMENSIONS.clear();
        current = null;
        changes++;
    }

    public static void onBiome(BiomeAnswerS2CPacket answer) {
        Optional<ResourceLocation> previous = dimension(answer.dimension()).biomes.put(ChunkPos.asLong(answer.chunkX(), answer.chunkZ()), answer.biome());
        biomeAskedAt = 0L;
        if (!answer.biome().equals(previous)) changes++;
    }

    public static @Nullable ResourceLocation biomeAt(ResourceKey<Level> dimension, int blockX, int blockZ) {
        DimensionCache cache = DIMENSIONS.get(dimension);
        if (cache == null) return null;
        Period period = JournalApi.worldWrap().period(dimension);
        int chunkX = wrapChunkX(period, SectionPos.blockToSectionCoord(blockX));
        int chunkZ = wrapChunkZ(period, SectionPos.blockToSectionCoord(blockZ));
        if (tile(cache, chunkX, chunkZ) == 0) return null;
        Optional<ResourceLocation> biome = cache.biomes.get(ChunkPos.asLong(chunkX, chunkZ));
        if (biome != null) return biome.orElse(null);
        long now = Util.getMillis();
        if (now - biomeAskedAt < RETRY_MILLIS) return null;
        biomeAskedAt = now;
        ServerJournal.send(new BiomeRequestC2SPacket(dimension, chunkX, chunkZ));
        return null;
    }

    public static boolean hasTile(ResourceKey<Level> dimension, int blockX, int blockZ) {
        DimensionCache cache = DIMENSIONS.get(dimension);
        if (cache == null) return false;
        Period period = JournalApi.worldWrap().period(dimension);
        return tile(cache, wrapChunkX(period, SectionPos.blockToSectionCoord(blockX)), wrapChunkZ(period, SectionPos.blockToSectionCoord(blockZ))) != 0;
    }

    /** Whether a chunk within {@code reach} chunks of this one on both axes holds a structure tile {@code near} accepts. */
    static boolean structureNear(ResourceKey<Level> dimension, int chunkX, int chunkZ, int reach, NoteContexts.Near near) {
        DimensionCache cache = DIMENSIONS.get(dimension);
        if (cache == null) return false;
        Period period = JournalApi.worldWrap().period(dimension);
        TextureSet[] palette = palette(dimension);
        long lastKey = Long.MIN_VALUE;
        Region region = null;
        for (int z = chunkZ - reach; z <= chunkZ + reach; z++) {
            int wrappedZ = wrapChunkZ(period, z);
            for (int x = chunkX - reach; x <= chunkX + reach; x++) {
                int wrappedX = wrapChunkX(period, x);
                long key = ChunkPos.asLong(wrappedX >> RegionPos.SHIFT, wrappedZ >> RegionPos.SHIFT);
                if (key != lastKey) {
                    lastKey = key;
                    region = cache.regions.get(key);
                }
                if (region == null) continue;
                short tile = region.tile(RegionPos.index(wrappedX, wrappedZ));
                if (tile != 0 && tile < palette.length && palette[tile].structure() && near.accepts(cache.palette.get(tile))) return true;
            }
        }
        return false;
    }

    /** Whether any chunk in the rectangle, bounds inclusive, has a tile. */
    static boolean anyTile(ResourceKey<Level> dimension, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        DimensionCache cache = DIMENSIONS.get(dimension);
        if (cache == null) return false;
        Period period = JournalApi.worldWrap().period(dimension);
        long lastKey = Long.MIN_VALUE;
        Region region = null;
        for (int z = minChunkZ; z <= maxChunkZ; z++) {
            int wrappedZ = wrapChunkZ(period, z);
            for (int x = minChunkX; x <= maxChunkX; x++) {
                int wrappedX = wrapChunkX(period, x);
                long key = ChunkPos.asLong(wrappedX >> RegionPos.SHIFT, wrappedZ >> RegionPos.SHIFT);
                if (key != lastKey) {
                    lastKey = key;
                    region = cache.regions.get(key);
                }
                if (region != null && region.tile(RegionPos.index(wrappedX, wrappedZ)) != 0) return true;
            }
        }
        return false;
    }

    public static boolean isKnown(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        DimensionCache cache = DIMENSIONS.get(dimension);
        if (cache == null) return false;
        Period period = JournalApi.worldWrap().period(dimension);
        int wrappedX = wrapChunkX(period, chunkX);
        int wrappedZ = wrapChunkZ(period, chunkZ);
        Region region = cache.regions.get(ChunkPos.asLong(wrappedX >> RegionPos.SHIFT, wrappedZ >> RegionPos.SHIFT));
        return region != null && RegionPos.has(region.known, RegionPos.index(wrappedX, wrappedZ));
    }

    static TextureSet[] palette(ResourceKey<Level> dimension) {
        DimensionCache cache = dimension(dimension);
        if (cache.resolved == null || cache.resolvedGeneration != TileTextures.generation()) {
            TextureSet[] resolved = new TextureSet[cache.palette.size()];
            for (int i = 0; i < resolved.length; i++) resolved[i] = TileTextures.set(cache.palette.get(i));
            cache.resolved = resolved;
            cache.resolvedGeneration = TileTextures.generation();
        }
        return cache.resolved;
    }

    static Long2ObjectMap<Region> regions(ResourceKey<Level> dimension) {
        return dimension(dimension).regions;
    }

    static List<ResourceLocation> paletteIds(ResourceKey<Level> dimension) {
        return dimension(dimension).palette;
    }

    static long paletteStamp(ResourceKey<Level> dimension) {
        return dimension(dimension).paletteStamp;
    }

    /** Returns a counter that grows whenever any cached tile, palette or biome changes, in any dimension. */
    static long revision() {
        return changes;
    }

    static void fill(ResourceKey<Level> dimension, short[] grid, boolean[] heard, int firstChunkX, int firstChunkZ, int step, int columns, int rows) {
        DimensionCache cache = dimension(dimension);
        Period period = JournalApi.worldWrap().period(dimension);
        clock++;
        boolean hearsay = ClientModules.enabled(JournalModule.HEARSAY);
        long lastKey = Long.MIN_VALUE;
        Region region = null;
        int stride = columns + 2;
        for (int row = 0; row < rows + 2; row++) {
            int chunkZ = wrapChunkZ(period, firstChunkZ + (row - 1) * step);
            for (int column = 0; column < stride; column++) {
                int chunkX = wrapChunkX(period, firstChunkX + (column - 1) * step);
                long key = ChunkPos.asLong(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
                if (key != lastKey) {
                    lastKey = key;
                    region = cache.regions.get(key);
                    if (region != null) region.usedAt = clock;
                }
                int index = RegionPos.index(chunkX, chunkZ);
                boolean byHearsay = region != null && region.heard(index);
                grid[row * stride + column] = region == null || byHearsay && !hearsay ? 0 : region.tiles[index];
                heard[row * stride + column] = byHearsay;
            }
        }
    }

    static void request(ResourceKey<Level> dimension, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        DimensionCache cache = dimension(dimension);
        Period period = JournalApi.worldWrap().period(dimension);
        long now = Util.getMillis();
        DUE.clear();
        if (period == null) {
            collectDue(cache, DUE, minChunkX - 1, minChunkZ - 1, maxChunkX + 1, maxChunkZ + 1, now);
        } else {
            int size = SectionPos.blockToSectionCoord(period.size());
            for (int[] columns : wrapped(minChunkX - 1, maxChunkX + 1, SectionPos.blockToSectionCoord(period.minX()), size)) {
                for (int[] rows : wrapped(minChunkZ - 1, maxChunkZ + 1, SectionPos.blockToSectionCoord(period.minZ()), size)) {
                    collectDue(cache, DUE, columns[0], rows[0], columns[1], rows[1], now);
                }
            }
        }
        if (!DUE.isEmpty()) ServerJournal.send(new RegionRequestC2SPacket(dimension, List.copyOf(DUE)));
    }

    private static void collectDue(DimensionCache cache, List<RegionPos> due, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ, long now) {
        for (int regionZ = minChunkZ >> RegionPos.SHIFT; regionZ <= maxChunkZ >> RegionPos.SHIFT && due.size() < RegionRequestC2SPacket.MAX_REGIONS; regionZ++) {
            for (int regionX = minChunkX >> RegionPos.SHIFT; regionX <= maxChunkX >> RegionPos.SHIFT && due.size() < RegionRequestC2SPacket.MAX_REGIONS; regionX++) {
                long key = ChunkPos.asLong(regionX, regionZ);
                Region region = cache.regions.get(key);
                long asked = cache.requested.get(key);
                boolean stale = region == null ? now - asked >= RETRY_MILLIS : now - Math.max(region.syncedAt, asked) >= REFRESH_MILLIS;
                if (!stale) continue;
                cache.requested.put(key, now);
                due.add(new RegionPos(regionX, regionZ));
            }
        }
    }

    private static List<int[]> wrapped(int min, int max, int base, int size) {
        List<int[]> intervals = new ArrayList<>();
        for (int copy = Math.floorDiv(min - base, size); copy <= Math.floorDiv(max - base, size) && intervals.size() < MAX_COPIES; copy++) {
            int shift = copy * size;
            intervals.add(new int[]{Math.max(min, base + shift) - shift, Math.min(max, base + shift + size - 1) - shift});
        }
        return intervals;
    }

    static int wrapChunkX(@Nullable Period period, int chunkX) {
        if (period == null) return chunkX;
        int base = SectionPos.blockToSectionCoord(period.minX());
        return base + Math.floorMod(chunkX - base, SectionPos.blockToSectionCoord(period.size()));
    }

    static int wrapChunkZ(@Nullable Period period, int chunkZ) {
        if (period == null) return chunkZ;
        int base = SectionPos.blockToSectionCoord(period.minZ());
        return base + Math.floorMod(chunkZ - base, SectionPos.blockToSectionCoord(period.size()));
    }

    private static DimensionCache dimension(ResourceKey<Level> dimension) {
        return DIMENSIONS.computeIfAbsent(dimension, key -> new DimensionCache());
    }

    private static short tile(DimensionCache cache, int chunkX, int chunkZ) {
        Region region = cache.regions.get(ChunkPos.asLong(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT));
        return region == null ? 0 : region.tile(RegionPos.index(chunkX, chunkZ));
    }

    private static void evict(DimensionCache cache) {
        LocalPlayer player = Minecraft.getInstance().player;
        int homeX = player == null ? 0 : player.chunkPosition().x >> RegionPos.SHIFT;
        int homeZ = player == null ? 0 : player.chunkPosition().z >> RegionPos.SHIFT;
        while (cache.regions.size() > MapSettings.regionCacheLimit) {
            long oldestKey = 0L;
            long oldestUse = Long.MAX_VALUE;
            ObjectIterator<Long2ObjectMap.Entry<Region>> entries = cache.regions.long2ObjectEntrySet().fastIterator();
            while (entries.hasNext()) {
                Long2ObjectMap.Entry<Region> entry = entries.next();
                if (entry.getValue().usedAt >= oldestUse || isHome(entry.getLongKey(), homeX, homeZ)) continue;
                oldestUse = entry.getValue().usedAt;
                oldestKey = entry.getLongKey();
            }
            if (oldestUse == Long.MAX_VALUE) return;
            cache.regions.remove(oldestKey);
            cache.requested.remove(oldestKey);
            changes++;
        }
    }

    private static boolean isHome(long regionKey, int homeX, int homeZ) {
        return Math.abs(ChunkPos.getX(regionKey) - homeX) <= HOME_REGIONS && Math.abs(ChunkPos.getZ(regionKey) - homeZ) <= HOME_REGIONS;
    }

    private static final class DimensionCache {

        private final List<ResourceLocation> palette = new ArrayList<>();
        private final Long2ObjectOpenHashMap<Region> regions = new Long2ObjectOpenHashMap<>();
        private final Long2LongOpenHashMap requested = new Long2LongOpenHashMap();
        private final Long2ObjectOpenHashMap<Optional<ResourceLocation>> biomes = new Long2ObjectOpenHashMap<>();
        private TextureSet[] resolved;
        private int resolvedGeneration;
        private long paletteStamp;
    }

    static final class Region {

        private short[] tiles;
        private long[] known;
        private long[] heard;
        private long syncedAt;
        private long usedAt;
        private long stamp;

        short tile(int index) {
            return heard(index) && !ClientModules.enabled(JournalModule.HEARSAY) ? 0 : tiles[index];
        }

        long stamp() {
            return stamp;
        }

        private boolean heard(int index) {
            return RegionPos.has(heard, index);
        }

        /** Whether the sync carries exactly what this region holds. */
        private boolean holds(RegionSyncS2CPacket sync) {
            return Arrays.equals(tiles, sync.tiles()) && Arrays.equals(known, sync.known()) && Arrays.equals(heard, sync.heard());
        }

        private void set(int index, short tile, boolean byHearsay) {
            if (tiles[index] == tile && heard(index) == byHearsay) return;
            tiles[index] = tile;
            stamp = ++changes;
            if (byHearsay) RegionPos.set(heard, index);
            else RegionPos.clear(heard, index);
        }
    }
}
