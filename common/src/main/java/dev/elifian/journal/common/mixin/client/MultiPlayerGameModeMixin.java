package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.ServerJournal;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {

    // Cancels creative-mode item adds and drops the server does not know, so they never reach it.
    @Inject(method = "handleCreativeModeItemAdd", at = @At("HEAD"), cancellable = true)
    private void wanderersJournal$keepUnknownItemAdd(ItemStack stack, int slotId, CallbackInfo callback) {
        if (ServerJournal.unknownToServer(stack)) callback.cancel();
    }

    @Inject(method = "handleCreativeModeItemDrop", at = @At("HEAD"), cancellable = true)
    private void wanderersJournal$keepUnknownItemDrop(ItemStack stack, CallbackInfo callback) {
        if (ServerJournal.unknownToServer(stack)) callback.cancel();
    }
}
