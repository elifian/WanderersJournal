package dev.elifian.journal.common.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.elifian.journal.common.marker.block.BlockMarkers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {

    @Shadow
    @Final
    Level level;

    @Shadow
    private boolean loaded;

    // Stands in for a block-changed event; changes before the chunk is loaded are ignored.
//#if MC >= 26.1
    //$$ @Inject(method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"))
//#else
    @Inject(method = "setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"))
//#endif
    private void wanderersJournal$blockChanged(CallbackInfoReturnable<BlockState> callback, @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) BlockState state) {
        if (callback.getReturnValue() != null && loaded && level instanceof ServerLevel server) {
            BlockMarkers.changed(server, pos, state);
        }
    }

    // Stands in for a chunk-loaded event on the logical server.
    @Inject(method = "registerTickContainerInLevel(Lnet/minecraft/server/level/ServerLevel;)V", at = @At("TAIL"))
    private void wanderersJournal$loaded(ServerLevel level, CallbackInfo callback) {
        BlockMarkers.chunkLoaded(level, ((LevelChunk) (Object) this).getPos());
    }
//#if MC >= 26.1
//$$
    //$$ // Brackets worldgen post-processing so BlockMarkers can tell generated blocks from placed ones.
    //$$ @WrapMethod(method = "postProcessGeneration(Lnet/minecraft/server/level/ServerLevel;)V")
    //$$ private void wanderersJournal$postProcessGeneration(ServerLevel level, Operation<Void> original) {
        //$$ BlockMarkers.generating(() -> original.call(level));
    //$$ }
//#else

    // Brackets worldgen post-processing so BlockMarkers can tell generated blocks from placed ones.
    @WrapMethod(method = "postProcessGeneration()V")
    private void wanderersJournal$postProcessGeneration(Operation<Void> original) {
        BlockMarkers.generating(() -> original.call());
    }
//#endif
}
