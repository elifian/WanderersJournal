package dev.elifian.journal.common.client.local;

import dev.elifian.journal.common.map.BiomeSampler;
import dev.elifian.journal.common.map.ChunkClassifier;
import dev.elifian.journal.common.map.ChunkSpiral;
import dev.elifian.journal.common.map.DimensionPalette;
import dev.elifian.journal.common.map.MapFiles;
import dev.elifian.journal.common.map.MapScanner;
import dev.elifian.journal.common.map.RegionPos;
import dev.elifian.journal.common.map.ServerMapSettings;
import dev.elifian.journal.common.map.rules.MapRules;
import dev.elifian.journal.common.network.ClientPayloads;
import dev.elifian.journal.common.network.c2s.BiomeRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.BiomeSearchC2SPacket;
import dev.elifian.journal.common.network.c2s.RegionRequestC2SPacket;
import dev.elifian.journal.common.network.s2c.BiomeAnswerS2CPacket;
import dev.elifian.journal.common.network.s2c.BiomeFoundS2CPacket;
import dev.elifian.journal.common.network.s2c.PaletteSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.RegionSyncS2CPacket;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

final class LocalMap {

    private static final Set<Heightmap.Types> SURFACE = EnumSet.of(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);

    private final MapFiles files;
    private final MapRules rules;
    private final Map<ResourceKey<Level>, Dimension> dimensions = new HashMap<>();
    private long nextPass;

    private LocalMap(MapFiles files, MapRules rules) {
        this.files = files;
        this.rules = rules;
    }

    static LocalMap read(MapFiles files, Path root, MapRules rules) {
        LocalMap map = new LocalMap(files, rules);
        Map<ResourceKey<Level>, List<Path>> stored = new HashMap<>();
        for (Path file : files.regionFiles(root)) {
            stored.computeIfAbsent(files.dimensionOf(root, file), key -> new ArrayList<>()).add(file);
        }
        stored.forEach((key, regionFiles) -> {
            Dimension dimension = files.read(files.palette(key), Dimension::read);
            if (dimension == null) return;
            for (Path file : regionFiles) {
                RegionPos pos = files.regionOf(file);
                Region region = pos == null ? null : files.read(file, Region::read);
                if (region != null) dimension.regions.put(ChunkPos.asLong(pos.x(), pos.z()), region);
            }
            map.dimensions.put(key, dimension);
        });
        return map;
    }

    void tick(ClientLevel level, LocalPlayer player, long tick) {
        ServerMapSettings settings = ServerMapSettings.current();
        if (tick < nextPass || settings.ignoredDimensions().contains(level.dimension().location())) return;
        nextPass = tick + settings.scanIntervalTicks();
        Dimension dimension = dimension(level.dimension());
        int seaLevel = ChunkClassifier.seaLevel(level);
        int minute = MapScanner.minute();
        int budget = settings.chunksPerTick();
        ChunkPos center = player.chunkPosition();
        for (int packed : ChunkSpiral.offsets(settings.scanRadius())) {
            int chunkX = center.x + ChunkSpiral.dx(packed);
            int chunkZ = center.z + ChunkSpiral.dz(packed);
            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
            if (chunk == null) continue;
            Region region = dimension.region(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
            int index = RegionPos.index(chunkX, chunkZ);
            int scannedAt = region.scanned[index];
            if (scannedAt != 0 && minute - scannedAt < settings.rescanMinutes()) continue;
            if (budget == 0) {
                nextPass = tick + 1;
                break;
            }
            budget--;
            scan(level, chunk, dimension, region, index, seaLevel);
            region.scanned[index] = minute;
        }
        publish(level.dimension(), dimension);
    }

    void send(RegionRequestC2SPacket request) {
        Dimension dimension = dimensions.get(request.dimension());
        if (dimension == null) return;
        sendPalette(request.dimension(), dimension);
        for (RegionPos pos : request.regions()) {
            Region region = dimension.regions.get(ChunkPos.asLong(pos.x(), pos.z()));
            if (region != null) sendRegion(request.dimension(), pos, region);
        }
    }

    void answer(BiomeRequestC2SPacket request) {
        ClientPayloads.accept(new BiomeAnswerS2CPacket(request.dimension(), request.chunkX(), request.chunkZ(), biome(request.dimension(), request.chunkX(), request.chunkZ())));
    }

    void search(BiomeSearchC2SPacket search) {
        Dimension dimension = dimensions.get(search.dimension());
        if (dimension == null || search.biomes().isEmpty()) return;
        List<ResourceLocation> ids = dimension.biomes.ids();
        boolean[] wanted = new boolean[ids.size()];
        for (int i = 1; i < wanted.length; i++) wanted[i] = search.biomes().contains(ids.get(i));
        LongArrayList chunks = new LongArrayList();
        for (Long2ObjectMap.Entry<Region> entry : dimension.regions.long2ObjectEntrySet()) {
            int regionX = ChunkPos.getX(entry.getLongKey());
            int regionZ = ChunkPos.getZ(entry.getLongKey());
            short[] biomes = entry.getValue().biomes;
            for (int index = 0; index < biomes.length; index++) {
                if (biomes[index] < wanted.length && wanted[biomes[index]]) {
                    chunks.add(ChunkPos.asLong(RegionPos.chunkX(regionX, index), RegionPos.chunkZ(regionZ, index)));
                }
            }
        }
        ClientPayloads.accept(new BiomeFoundS2CPacket(search.search(), chunks, true));
    }

    void save() {
        dimensions.forEach((key, dimension) -> {
            if (dimension.tiles.takeDirty() | dimension.biomes.takeDirty()) {
                List<ResourceLocation> tiles = List.copyOf(dimension.tiles.ids());
                List<ResourceLocation> biomes = List.copyOf(dimension.biomes.ids());
                files.write(files.palette(key), out -> {
                    DimensionPalette.writeIds(out, tiles);
                    DimensionPalette.writeIds(out, biomes);
                });
            }
            for (Long2ObjectMap.Entry<Region> entry : dimension.regions.long2ObjectEntrySet()) {
                Region region = entry.getValue();
                if (!region.dirty) continue;
                region.dirty = false;
                Region snapshot = region.copy();
                files.write(files.tiles(key, ChunkPos.getX(entry.getLongKey()), ChunkPos.getZ(entry.getLongKey())), snapshot::write);
            }
        });
    }

    private void scan(ClientLevel level, LevelChunk chunk, Dimension dimension, Region region, int index, int seaLevel) {
        Heightmap.primeHeightmaps(chunk, SURFACE);
        ResourceLocation tile = ChunkClassifier.terrain(level, chunk, rules, seaLevel);
        short tileId = tile == null ? 0 : dimension.tiles.indexOf(tile);
        short biomeId = BiomeSampler.surface(level, chunk, seaLevel).map(dimension.biomes::indexOf).orElse((short) 0);
        region.dirty = true;
        if (region.scanned[index] != 0 && region.tiles[index] == tileId && region.biomes[index] == biomeId) return;
        region.tiles[index] = tileId;
        region.biomes[index] = biomeId;
        region.changed = true;
    }

    private void publish(ResourceKey<Level> key, Dimension dimension) {
        sendPalette(key, dimension);
        for (Long2ObjectMap.Entry<Region> entry : dimension.regions.long2ObjectEntrySet()) {
            Region region = entry.getValue();
            if (!region.changed) continue;
            region.changed = false;
            sendRegion(key, new RegionPos(ChunkPos.getX(entry.getLongKey()), ChunkPos.getZ(entry.getLongKey())), region);
        }
    }

    private Optional<ResourceLocation> biome(ResourceKey<Level> key, int chunkX, int chunkZ) {
        Dimension dimension = dimensions.get(key);
        Region region = dimension == null ? null : dimension.regions.get(ChunkPos.asLong(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT));
        short biome = region == null ? 0 : region.biomes[RegionPos.index(chunkX, chunkZ)];
        return biome == 0 ? Optional.empty() : Optional.of(dimension.biomes.ids().get(biome));
    }

    private Dimension dimension(ResourceKey<Level> key) {
        return dimensions.computeIfAbsent(key, ignored -> new Dimension());
    }

    private static void sendPalette(ResourceKey<Level> key, Dimension dimension) {
        List<ResourceLocation> ids = dimension.tiles.ids();
        if (dimension.paletteSent == ids.size()) return;
        ClientPayloads.accept(new PaletteSyncS2CPacket(key, dimension.paletteSent, List.copyOf(ids.subList(dimension.paletteSent, ids.size()))));
        dimension.paletteSent = ids.size();
    }

    private static void sendRegion(ResourceKey<Level> key, RegionPos pos, Region region) {
        ClientPayloads.accept(new RegionSyncS2CPacket(key, pos, region.tiles.clone(), region.known(), new long[RegionPos.WORDS]));
    }

    private static final class Dimension {

        private final DimensionPalette tiles = new DimensionPalette();
        private final DimensionPalette biomes = new DimensionPalette();
        private final Long2ObjectOpenHashMap<Region> regions = new Long2ObjectOpenHashMap<>();
        private int paletteSent;

        private Region region(int regionX, int regionZ) {
            return regions.computeIfAbsent(ChunkPos.asLong(regionX, regionZ), key -> new Region());
        }

        private static Dimension read(DataInputStream in, int version) throws IOException {
            Dimension dimension = new Dimension();
            dimension.tiles.load(DimensionPalette.readIds(in));
            dimension.biomes.load(DimensionPalette.readIds(in));
            return dimension;
        }
    }

    private static final class Region {

        private final short[] tiles = new short[RegionPos.CHUNKS];
        private final short[] biomes = new short[RegionPos.CHUNKS];
        private final int[] scanned = new int[RegionPos.CHUNKS];
        private boolean dirty;
        private boolean changed;

        private long[] known() {
            long[] known = new long[RegionPos.WORDS];
            for (int index = 0; index < scanned.length; index++) if (scanned[index] != 0) RegionPos.set(known, index);
            return known;
        }

        private Region copy() {
            Region copy = new Region();
            System.arraycopy(tiles, 0, copy.tiles, 0, tiles.length);
            System.arraycopy(biomes, 0, copy.biomes, 0, biomes.length);
            System.arraycopy(scanned, 0, copy.scanned, 0, scanned.length);
            return copy;
        }

        private void write(DataOutputStream out) throws IOException {
            for (short tile : tiles) out.writeShort(tile);
            for (short biome : biomes) out.writeShort(biome);
            for (int minute : scanned) out.writeInt(minute);
        }

        private static Region read(DataInputStream in, int version) throws IOException {
            Region region = new Region();
            for (int i = 0; i < region.tiles.length; i++) region.tiles[i] = in.readShort();
            for (int i = 0; i < region.biomes.length; i++) region.biomes[i] = in.readShort();
            for (int i = 0; i < region.scanned.length; i++) region.scanned[i] = in.readInt();
            return region;
        }
    }
}
