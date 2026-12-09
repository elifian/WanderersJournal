//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.elifian.journal.common.client.scrap.FramedScrap;
import dev.elifian.journal.common.client.scrap.ScrapFrames;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {

    private static final float ITEM_SCALE = 0.5f;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V", at = @At("TAIL"))
    private void wanderersJournal$prepareScrap(ItemFrame frame, ItemFrameRenderState state, float partialTicks, CallbackInfo callback) {
        ((FramedScrap) state).wanderersJournal$setScrap(ScrapFrames.prepare(frame, frame.getItem()));
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void wanderersJournal$submitScrap(ItemStackRenderState item, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, int outline, Operation<Void> original, @Local(argsOnly = true) ItemFrameRenderState state) {
        ScrapFrames.Drawing scrap = ((FramedScrap) state).wanderersJournal$scrap();
        if (scrap == null) {
            original.call(item, poseStack, collector, light, overlay, outline);
            return;
        }
        poseStack.pushPose();
        poseStack.scale(1.0f / ITEM_SCALE, 1.0f / ITEM_SCALE, 1.0f / ITEM_SCALE);
        ScrapFrames.submit(scrap, poseStack, collector, state.lightCoords);
        poseStack.popPose();
    }
}
