package dev.elifian.journal.common.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Decides which marker a block state that appeared in the world gets; null when it gets none. Runs on the server thread at the end of the tick of the change, so block entity data set by placement is already there. */
@FunctionalInterface
public interface BlockMarkerRule {

    /** {@code placer} is the player whose item use placed the block, null for every other source; the marker check also asks with null, and a null answer there keeps the marker. */
    @Nullable BlockMarkerSpec match(ServerLevel level, BlockPos pos, BlockState state, @Nullable LivingEntity placer);
}
