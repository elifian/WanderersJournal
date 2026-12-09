//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.marker.LocatorBarMarkers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC >= 26.2
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.gui.contextualbar.LocatorBar;
//#else
//$$ import net.minecraft.client.gui.contextualbar.ContextualBarRenderer;
//$$ import net.minecraft.client.gui.contextualbar.LocatorBarRenderer;
//#endif
//#if MC < 26.4
//$$ import net.minecraft.client.DeltaTracker;
//#endif

//#if MC >= 26.2
@Mixin(LocatorBar.class)
public abstract class LocatorBarMixin implements ContextualBar {
//#else
//$$ @Mixin(LocatorBarRenderer.class)
//$$ public abstract class LocatorBarMixin implements ContextualBarRenderer {
//#endif

    private static final float VISIBLE_DEGREES = 60.0f;
    private static final float HALF_TRACK = 173.0f / 2.0f;
    private static final int DOT_SIZE = 9;
    private static final int DOT_RISE = 2;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
//#if MC >= 26.4
    private void wanderersJournal$drawMarkers(GuiGraphicsExtractor graphics, CallbackInfo callback) {
//#else
    //$$ private void wanderersJournal$drawMarkers(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo callback) {
//#endif
        int dotLeft = Mth.ceil((graphics.guiWidth() - DOT_SIZE) / 2.0f);
//#if MC >= 26.2
        float yaw = minecraft.gameRenderer.mainCamera().yRot();
//#else
        //$$ float yaw = minecraft.gameRenderer.getMainCamera().yRot();
//#endif
        LocatorBarMarkers.draw(graphics, minecraft.player, yaw, VISIBLE_DEGREES, dotLeft + DOT_SIZE / 2, HALF_TRACK, top(minecraft.getWindow()) - DOT_RISE, DOT_SIZE);
    }
}
