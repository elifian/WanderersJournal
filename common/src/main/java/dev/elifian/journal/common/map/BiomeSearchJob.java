package dev.elifian.journal.common.map;

import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.s2c.BiomeFoundS2CPacket;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.Iterator;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
//#if MC >= 26.4
//$$ import net.minecraft.world.level.biome.BiomeResolver;
//#endif

final class BiomeSearchJob {

    private static final int CHUNKS_PER_TICK = 96;
    private static final int CAVE_DEPTH = 40;
    private static final int FLOOR_OFFSET = 12;

    private final int search;
    private final ServerLevel level;
    private final String owner;
    private final Set<ResourceKey<Biome>> biomes;
    private final Iterator<RegionPos> regions;
    private final int[] quartHeights;
    private final LongArrayList found = new LongArrayList();
    private RegionPos region = new RegionPos(0, 0);
    private int index = RegionPos.CHUNKS;
//#if MC >= 26.4
    //$$ private final NoiseBiomeResolver noise;
//#endif

    BiomeSearchJob(int search, ServerLevel level, String owner, Set<ResourceKey<Biome>> biomes, Iterator<RegionPos> regions) {
        this.search = search;
        this.level = level;
        this.owner = owner;
        this.biomes = biomes;
        this.regions = regions;
        int sea = ChunkClassifier.seaLevel(level);
        quartHeights = new int[]{QuartPos.fromBlock(sea), QuartPos.fromBlock(sea - CAVE_DEPTH), QuartPos.fromBlock(level.getMinBuildHeight() + FLOOR_OFFSET)};
//#if MC >= 26.4
        //$$ noise = level.getChunkSource().getGenerator().getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
//#endif
    }

    boolean step(ServerPlayer player, Knowledge knowledge) {
        int budget = CHUNKS_PER_TICK;
        while (budget > 0) {
            if (index >= RegionPos.CHUNKS) {
                if (!regions.hasNext()) {
                    send(player, true);
                    return true;
                }
                region = regions.next();
                index = 0;
            }
            KnowledgeRegion known = knowledge.region(owner, level.dimension(), region.x(), region.z());
            for (; index < RegionPos.CHUNKS && budget > 0; index++) {
                if (!known.has(index)) continue;
                budget--;
                int chunkX = RegionPos.chunkX(region.x(), index);
                int chunkZ = RegionPos.chunkZ(region.z(), index);
                if (matches(chunkX, chunkZ)) found.add(ChunkPos.asLong(chunkX, chunkZ));
            }
        }
        if (!found.isEmpty()) send(player, false);
        return false;
    }

    private boolean matches(int chunkX, int chunkZ) {
        int quartX = QuartPos.fromSection(chunkX) + 2;
        int quartZ = QuartPos.fromSection(chunkZ) + 2;
        for (int quartY : quartHeights) {
//#if MC >= 26.4
            //$$ Holder<Biome> biome = noise.getNoiseBiome(quartX, quartY, quartZ);
//#else
            Holder<Biome> biome = level.getUncachedNoiseBiome(quartX, quartY, quartZ);
//#endif
            if (biome.unwrapKey().filter(biomes::contains).isPresent()) return true;
        }
        return false;
    }

    private void send(ServerPlayer player, boolean done) {
        NetworkProtocol.send(player, new BiomeFoundS2CPacket(search, new LongArrayList(found), done));
        found.clear();
    }
}
