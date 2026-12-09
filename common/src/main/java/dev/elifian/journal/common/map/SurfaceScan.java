package dev.elifian.journal.common.map;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.map.rules.BiomeTile;
import dev.elifian.journal.common.map.rules.MapRules;
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.world.level.dimension.DimensionType;
//#endif
//#if MC < 26.1
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
//#endif

final class SurfaceScan {

    private static final BiomeTile LAVA = BiomeTile.plain(WanderersJournal.id("lava"));
    private static final BiomeTile LAVA_SHORE = BiomeTile.plain(WanderersJournal.id("lava_shore"));
    private static final BiomeTile RAVINE = BiomeTile.plain(WanderersJournal.id("ravine"));
    private static final BiomeTile SWAMP_WATER = BiomeTile.plain(WanderersJournal.id("swamp_water"));
    private static final BiomeTile SEA = BiomeTile.plain(WanderersJournal.id("water"));
    private static final BiomeTile POND = BiomeTile.plain(WanderersJournal.id("ow_river"));
    private static final BiomeTile VOID = BiomeTile.plain(WanderersJournal.id("end_void"));
    private static final int HILL_ELEVATION = 30;
    private static final int PEAK_ELEVATION = 55;
    private static final int MIN_LAND_COLUMNS = 64;
    private static final int RAVINE_DEPTH = 7;
    private static final int NETHER_PROBE_HEIGHT = 19;

    private SurfaceScan() {
    }

    static @Nullable ResourceLocation scan(Level level, LevelChunk chunk, MapRules rules, int seaLevel) {
        if (level.dimensionType().hasCeiling()) return nether(chunk, rules, seaLevel);
//#if MC >= 26.1
        //$$ if (level.dimensionType().skybox() == DimensionType.Skybox.END) {
//#else
        if (level.dimensionType().effectsLocation().equals(BuiltinDimensionTypes.END_EFFECTS)) {
//#endif
            return end(level, chunk, rules);
        }
        return overworld(level, chunk, rules, seaLevel);
    }

    private static @Nullable ResourceLocation overworld(Level level, LevelChunk chunk, MapRules rules, int sea) {
        Object2IntLinkedOpenHashMap<BiomeTile> votes = new Object2IntLinkedOpenHashMap<>();
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        int landColumns = 0;
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        long total = 0;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int y = surface.getFirstAvailable(x, z) - 1;
                if (y < level.getMinBuildHeight()) continue;
                int blockX = minX + x;
                int blockZ = minZ + z;
                BlockState state = chunk.getBlockState(pos.set(blockX, y, blockZ));
                Holder<Biome> biome = chunk.getNoiseBiome(blockX >> 2, y >> 2, blockZ >> 2);
                MapRules.Resolved resolved = rules.biome(biome);
                boolean water = state.getFluidState().is(FluidTags.WATER);
                boolean lava = state.getFluidState().is(FluidTags.LAVA);
                if (y < sea - RAVINE_DEPTH) {
                    votes.addTo(RAVINE, 12);
                } else if (lava) {
                    votes.addTo(LAVA, 6);
                } else if (water && resolved != null && resolved.weight() == MapRules.SHORE_WEIGHT) {
                    // At the shore weight, so a beach chunk goes to whichever of sand and sea covers more of it.
                    votes.addTo(SEA, MapRules.SHORE_WEIGHT);
                } else if (water && (resolved == null || resolved.weight() < MapRules.WATER_WEIGHT)) {
                    votes.addTo(biome.is(BiomeTags.HAS_RUINED_PORTAL_SWAMP) ? SWAMP_WATER : POND, MapRules.WATER_WEIGHT);
                } else if (resolved != null) {
                    votes.addTo(resolved.tile(), resolved.weight());
                }
                if (water || lava || y < sea - RAVINE_DEPTH) continue;
                landColumns++;
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
                total += y;
            }
        }
        BiomeTile winner = winner(votes);
        if (winner == null) return null;
        if (landColumns < MIN_LAND_COLUMNS) return winner.tile();
        ServerMapSettings settings = ServerMapSettings.current();
        int relief = highest - lowest;
        int elevation = (int) (total / landColumns) - sea;
        if (elevation >= PEAK_ELEVATION || relief >= settings.peakRelief()) return winner.peaksTile();
        if (elevation >= HILL_ELEVATION || relief >= settings.hillRelief()) return winner.hillsTile();
        return winner.tile();
    }

    private static @Nullable ResourceLocation nether(LevelChunk chunk, MapRules rules, int seaLevel) {
        Object2IntLinkedOpenHashMap<BiomeTile> votes = new Object2IntLinkedOpenHashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int lavaY = seaLevel - 1;
        int probeY = lavaY + NETHER_PROBE_HEIGHT;
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int blockX = minX + x;
                int blockZ = minZ + z;
                Holder<Biome> biome = chunk.getNoiseBiome(blockX >> 2, lavaY >> 2, blockZ >> 2);
                MapRules.Resolved resolved = rules.biome(biome);
                if (resolved == null) continue;
                if (!biome.is(BiomeTags.IS_NETHER)) {
                    votes.addTo(resolved.tile(), resolved.weight());
                } else if (chunk.getBlockState(pos.set(blockX, lavaY, blockZ)).getFluidState().is(FluidTags.LAVA)) {
                    votes.addTo(LAVA, 1);
                } else if (chunk.getBlockState(pos.set(blockX, probeY, blockZ)).isAir()) {
                    votes.addTo(LAVA_SHORE, 1);
                } else {
                    votes.addTo(resolved.tile(), 2);
                }
            }
        }
        BiomeTile winner = winner(votes);
        return winner == null ? null : winner.tile();
    }

    private static @Nullable ResourceLocation end(Level level, LevelChunk chunk, MapRules rules) {
        Object2IntLinkedOpenHashMap<BiomeTile> votes = new Object2IntLinkedOpenHashMap<>();
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int blockX = minX + x;
                int blockZ = minZ + z;
                int y = surface.getFirstAvailable(x, z) - 1;
                if (y < level.getMinBuildHeight()) {
                    votes.addTo(VOID, 1);
                    continue;
                }
                Holder<Biome> biome = chunk.getNoiseBiome(blockX >> 2, y >> 2, blockZ >> 2);
                MapRules.Resolved resolved = rules.biome(biome);
                if (biome.is(Biomes.THE_VOID) || resolved == null) {
                    votes.addTo(VOID, 1);
                } else {
                    votes.addTo(resolved.tile(), chunk.getBlockState(pos.set(blockX, y, blockZ)).is(Blocks.END_STONE) ? 3 : 1);
                }
            }
        }
        BiomeTile winner = winner(votes);
        return winner == null ? null : winner.tile();
    }

    private static @Nullable BiomeTile winner(Object2IntLinkedOpenHashMap<BiomeTile> votes) {
        BiomeTile winner = null;
        int best = 0;
        for (Object2IntLinkedOpenHashMap.Entry<BiomeTile> entry : votes.object2IntEntrySet()) {
            if (entry.getIntValue() > best) {
                best = entry.getIntValue();
                winner = entry.getKey();
            }
        }
        return winner;
    }
}
