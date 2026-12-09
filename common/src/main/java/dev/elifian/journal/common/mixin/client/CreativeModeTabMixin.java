package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.ServerJournal;
import java.util.Collection;
import java.util.Set;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeTab.class)
public abstract class CreativeModeTabMixin {

    @Shadow
    private Collection<ItemStack> displayItems;

    @Shadow
    private Set<ItemStack> displayItemsSearchTab;

    // TAIL: filters after the tab and other mods have filled the display lists.
    @Inject(method = "buildContents", at = @At("TAIL"))
    private void wanderersJournal$hideUnknownItems(CreativeModeTab.ItemDisplayParameters parameters, CallbackInfo callback) {
        displayItems.removeIf(ServerJournal::unknownToServer);
        displayItemsSearchTab.removeIf(ServerJournal::unknownToServer);
    }
}
