//#file-if MC < 26.1
package dev.elifian.journal.common.mixin;

import dev.elifian.journal.common.item.InventoryChanged;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {

    // Stands in for an equipment-changed event.
    @Inject(method = "setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;)V", at = @At("RETURN"))
    private void wanderersJournal$equipped(CallbackInfo callback) {
        InventoryChanged.fire((Player) (Object) this);
    }
}
