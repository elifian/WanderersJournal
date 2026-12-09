package dev.elifian.journal.fabric.mixin;

import dev.elifian.journal.common.JournalLifecycle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mirrors NeoForge {@code LevelEvent.Save}: once per level after its chunks and entities, skipped under save-off. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {

    @Inject(method = "save", at = @At("TAIL"))
    private void wanderersJournal$saved(@Nullable ProgressListener progress, boolean flush, boolean skipSave, CallbackInfo callback) {
        if (!skipSave) JournalLifecycle.levelSaved();
    }
}
