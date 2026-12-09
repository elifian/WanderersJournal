//#file-if MC < 26.1
package dev.elifian.journal.common.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import dev.elifian.journal.common.client.marker.LocatorBarMarkers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "pl.fuzjajadrowa.locatorbar.client.MarkerRenderer")
public abstract class MarkerRendererMixin {

    private static final int BAR_CENTER_Y = 2;

    // Optional Locator Bar integration; @Pseudo keeps the mixin inert when that mod is absent.
    @Inject(method = "render", at = @At("HEAD"))
    private static void wanderersJournal$drawMarkers(CallbackInfo callback, @Local(argsOnly = true) GuiGraphics graphics, @Local(argsOnly = true) Player player, @Local(argsOnly = true, ordinal = 0) float yaw, @Local(argsOnly = true, ordinal = 1) float halfViewAngle, @Local(argsOnly = true, ordinal = 2) float centerX, @Local(argsOnly = true, ordinal = 3) int markerSize) {
        if (player instanceof LocalPlayer local) {
            LocatorBarMarkers.draw(graphics, local, yaw, halfViewAngle, centerX, centerX, BAR_CENTER_Y, markerSize);
        }
    }
}
