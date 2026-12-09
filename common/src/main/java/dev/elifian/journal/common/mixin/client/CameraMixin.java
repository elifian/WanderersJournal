//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.elifian.journal.common.client.find.SpyglassFocus;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @ModifyReturnValue(method = {"calculateFov", "calculateHudFov"}, at = @At("RETURN"))
    private float wanderersJournal$focusSpyglass(float fov) {
        return (float) SpyglassFocus.fov(fov);
    }
}
