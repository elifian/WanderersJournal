package dev.elifian.journal.common.map;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

final class DimensionMap {

    private final ResourceKey<Level> dimension;
    private final MapFiles files;
    private final DimensionPalette palette = new DimensionPalette();
    private final Long2ObjectOpenHashMap<TileRegion> regions = new Long2ObjectOpenHashMap<>();
    private long clock;

    DimensionMap(ResourceKey<Level> dimension, MapFiles files) {
        this.dimension = dimension;
        this.files = files;
        List<ResourceLocation> stored = files.read(files.palette(dimension), (in, version) -> DimensionPalette.readIds(in));
        if (stored != null) palette.load(stored);
    }

    DimensionPalette palette() {
        return palette;
    }

    TileRegion region(int regionX, int regionZ) {
        long key = ChunkPos.asLong(regionX, regionZ);
        TileRegion region = regions.get(key);
        if (region == null) {
            region = new TileRegion();
            TileRegion stored = files.read(files.tiles(dimension, regionX, regionZ), DimensionMap::readTiles);
            if (stored != null) region = stored;
            regions.put(key, region);
        }
        region.usedAt = clock;
        return region;
    }

    void tick(long clock) {
        this.clock = clock;
    }

    void save() {
        if (palette.takeDirty()) {
            List<ResourceLocation> snapshot = new ArrayList<>(palette.ids());
            files.write(files.palette(dimension), out -> DimensionPalette.writeIds(out, snapshot));
        }
        for (Long2ObjectMap.Entry<TileRegion> entry : regions.long2ObjectEntrySet()) {
            TileRegion region = entry.getValue();
            if (!region.dirty) continue;
            region.dirty = false;
            short[] snapshot = region.tiles.clone();
            int[] scanned = region.scanned.clone();
            long key = entry.getLongKey();
            files.write(files.tiles(dimension, (int) key, (int) (key >> 32)), out -> {
                for (short tile : snapshot) out.writeShort(tile);
                for (int minute : scanned) out.writeInt(minute);
            });
        }
    }

    void evict(long idleTicks) {
        regions.values().removeIf(region -> !region.dirty && clock - region.usedAt > idleTicks);
    }

    private static TileRegion readTiles(DataInputStream in, int version) throws IOException {
        TileRegion region = new TileRegion();
        for (int i = 0; i < region.tiles.length; i++) region.tiles[i] = in.readShort();
        if (version >= 2) for (int i = 0; i < region.scanned.length; i++) region.scanned[i] = in.readInt();
        return region;
    }
}
