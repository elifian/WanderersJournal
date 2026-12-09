package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.map.MapExport;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC < 26.3
import net.minecraft.client.DeltaTracker;
//#endif
//#if MC < 26.1
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.elifian.journal.common.client.find.SpyglassFocus;
//#endif

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    // HEAD: runs the map picture capture before the frame is drawn.
    @Inject(method = "render", at = @At("HEAD"))
//#if MC >= 26.3
    //$$ private void wanderersJournal$drawMapPicture(CallbackInfo callback) {
//#else
    private void wanderersJournal$drawMapPicture(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callback) {
//#endif
        MapExport.frame();
    }

    // HEAD: drops an unfinished picture before the renderer shuts down.
    @Inject(method = "close", at = @At("HEAD"))
    private void wanderersJournal$abandonMapPicture(CallbackInfo callback) {
        MapExport.close();
    }

//#if MC < 26.1
    // Stands in for a field-of-view event.
    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private double wanderersJournal$focusSpyglass(double fov) {
        return SpyglassFocus.fov(fov);
    }
//#endif
}
