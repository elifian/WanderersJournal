package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.ClientLifecycle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC < 26.1
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
//#endif

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    // Stands in for a client level-change event; TAIL so the new level is already assigned.
    @Inject(method = "setLevel", at = @At("TAIL"))
//#if MC >= 26.1
    //$$ private void wanderersJournal$levelChanged(ClientLevel level, CallbackInfo callback) {
//#else
    private void wanderersJournal$levelChanged(ClientLevel level, ReceivingLevelScreen.Reason reason, CallbackInfo callback) {
//#endif
        ClientLifecycle.levelChanged(level);
    }
}
