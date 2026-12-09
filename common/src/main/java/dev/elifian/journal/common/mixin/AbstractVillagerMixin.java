package dev.elifian.journal.common.mixin;

import dev.elifian.journal.common.rumor.RumorService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerMixin {

    @Shadow
    public abstract Player getTradingPlayer();

    // Stands in for a trade-completed event, which no loader provides.
    @Inject(method = "notifyTrade(Lnet/minecraft/world/item/trading/MerchantOffer;)V", at = @At("HEAD"))
    private void wanderersJournal$traded(MerchantOffer offer, CallbackInfo callback) {
        if (getTradingPlayer() instanceof ServerPlayer player) {
            RumorService.onTrade(player, (AbstractVillager) (Object) this);
        }
    }
}
