//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin;

import dev.elifian.journal.common.item.InventoryChanged;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerEquipment;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEquipment.class)
public abstract class PlayerEquipmentMixin {

    @Shadow
    @Final
    private Player player;

    @Inject(method = "set", at = @At("RETURN"))
    private void wanderersJournal$equipped(CallbackInfoReturnable<ItemStack> callback) {
        InventoryChanged.fire(player);
    }
}
