package dev.elifian.journal.fabric.mixin.client;

import dev.elifian.journal.common.client.hud.Minimap;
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
//#if MC >= 26.4
//$$ import net.minecraft.client.Minecraft;
//#else
import net.minecraft.client.DeltaTracker;
//#endif

//#if MC >= 26.2
//$$ @Mixin(Hud.class)
//#else
@Mixin(Gui.class)
//#endif
abstract class GuiMixin {

//#if MC >= 26.4
    //$$ @Inject(method = "renderDemoOverlay", at = @At("RETURN"))
    //$$ private void wanderersJournal$renderMinimap(GuiGraphics graphics, CallbackInfo callback) {
        //$$ Minimap.render(graphics, Minecraft.getInstance().getDeltaTracker());
    //$$ }
//#else
    @Inject(method = "renderDemoOverlay", at = @At("RETURN"))
    private void wanderersJournal$renderMinimap(GuiGraphics graphics, DeltaTracker delta, CallbackInfo callback) {
        Minimap.render(graphics, delta);
    }
//#endif
}
