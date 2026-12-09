package dev.elifian.journal.common.mixin;

import dev.elifian.journal.common.item.InventoryChanged;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public abstract class InventoryMixin {

    @Shadow
    @Final
    public Player player;

    // Stands in for an inventory-changed event; Inventory has no single change point, so each mutating method is listed.
    @Inject(method = {"setItem(ILnet/minecraft/world/item/ItemStack;)V", "removeItem(Lnet/minecraft/world/item/ItemStack;)V", "setPickedItem(Lnet/minecraft/world/item/ItemStack;)V", "pickSlot(I)V", "clearContent()V", "dropAll()V", "load(Lnet/minecraft/nbt/ListTag;)V"}, at = @At("RETURN"))
    private void wanderersJournal$changed(CallbackInfo callback) {
        InventoryChanged.fire(player);
    }

    @Inject(method = {"removeItem(II)Lnet/minecraft/world/item/ItemStack;", "removeItemNoUpdate(I)Lnet/minecraft/world/item/ItemStack;", "add(ILnet/minecraft/world/item/ItemStack;)Z", "clearOrCountMatchingItems(Ljava/util/function/Predicate;ILnet/minecraft/world/Container;)I"}, at = @At("RETURN"))
    private void wanderersJournal$changedReturning(CallbackInfoReturnable<?> callback) {
        InventoryChanged.fire(player);
    }
}
