package dev.elifian.journal.common.map;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

public final class BiomeSampler {

    private BiomeSampler() {
    }

    static Optional<ResourceLocation> surface(ServerLevel level, int chunkX, int chunkZ) {
        ServerChunkCache chunks = level.getChunkSource();
        LevelChunk chunk = chunks.getChunkNow(chunkX, chunkZ);
        if (chunk != null) return surface(level, chunk, ChunkClassifier.seaLevel(level));
        int x = SectionPos.sectionToBlockCoord(chunkX, 8);
        int z = SectionPos.sectionToBlockCoord(chunkZ, 8);
        int y = level.dimensionType().hasCeiling() ? ChunkClassifier.seaLevel(level) : chunks.getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, chunks.randomState());
        return biome(level, x, y, z);
    }

    public static Optional<ResourceLocation> surface(Level level, LevelChunk chunk, int seaLevel) {
        int x = chunk.getPos().getMiddleBlockX();
        int z = chunk.getPos().getMiddleBlockZ();
        int y = level.dimensionType().hasCeiling() ? seaLevel : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        return biome(level, x, y, z);
    }

    private static Optional<ResourceLocation> biome(Level level, int x, int y, int z) {
        return level.getBiome(new BlockPos(x, y, z)).unwrapKey().map(ResourceKey::location);
    }
}
