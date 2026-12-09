package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.find.SpyglassFocus;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC >= 26.2
//$$ import net.minecraft.client.gui.Hud;
//#else
import net.minecraft.client.gui.Gui;
//#endif
//#if MC >= 26.1
//$$ import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//$$ import dev.elifian.journal.common.client.marker.LocatorBarMarkers;
//$$ import net.minecraft.client.Minecraft;
//$$ import org.spongepowered.asm.mixin.Final;
//$$ import org.spongepowered.asm.mixin.Shadow;
//#endif

//#if MC >= 26.2
//$$ @Mixin(Hud.class)
//#else
@Mixin(Gui.class)
//#endif
public abstract class GuiMixin {

//#if MC >= 26.1
    //$$ @Shadow
    //$$ @Final
    //$$ private Minecraft minecraft;
//$$
//#endif
    // TAIL: draws over the vanilla spyglass scope.
    @Inject(method = "renderSpyglassOverlay", at = @At("TAIL"))
    private void wanderersJournal$renderSighting(GuiGraphics graphics, float scopeScale, CallbackInfo callback) {
        SpyglassFocus.render(graphics);
    }
//#if MC >= 26.1
//$$
    //$$ @ModifyExpressionValue(method = "nextContextualInfoState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/waypoints/ClientWaypointManager;hasWaypoints()Z"))
    //$$ private boolean wanderersJournal$showMarkerBar(boolean hasWaypoints) {
        //$$ return hasWaypoints || LocatorBarMarkers.any(minecraft.player);
    //$$ }
//#endif
}
