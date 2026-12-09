package dev.elifian.journal.common.map;

import dev.elifian.journal.common.map.rules.MapRules;
import dev.elifian.journal.common.map.rules.TileTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

final class TriggerScan {

    private TriggerScan() {
    }

    static @Nullable ResourceLocation match(LevelChunk chunk, MapRules rules) {
        if (rules.triggers().isEmpty()) return null;
        Heightmap ground = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);
        BlockState[] tops = new BlockState[256];
        int[] heights = new int[256];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int y = ground.getFirstAvailable(x, z) - 1;
                heights[z << 4 | x] = y;
                tops[z << 4 | x] = chunk.getBlockState(pos.set(minX + x, y, minZ + z));
            }
        }
        for (TileTrigger trigger : rules.triggers()) {
            int columns = 0;
            for (int i = 0; i < 256; i++) {
                if (trigger.matches(tops[i]) && !excluded(chunk, trigger, minX + (i & 15), heights[i], minZ + (i >> 4))) {
                    columns++;
                }
            }
            if (columns >= trigger.min()) return trigger.tile();
        }
        return null;
    }

    private static boolean excluded(LevelChunk chunk, TileTrigger trigger, int blockX, int y, int blockZ) {
        if (trigger.exceptBiomeNamespaces().isEmpty()) return false;
        return chunk.getNoiseBiome(blockX >> 2, y >> 2, blockZ >> 2).unwrapKey().map(key -> trigger.exceptBiomeNamespaces().contains(key.location().getNamespace())).orElse(false);
    }
}
