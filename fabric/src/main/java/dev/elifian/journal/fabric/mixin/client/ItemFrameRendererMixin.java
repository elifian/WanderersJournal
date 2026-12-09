//#file-if MC < 26.1
package dev.elifian.journal.fabric.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.elifian.journal.common.client.scrap.ScrapFrames;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemFrameRenderer.class)
abstract class ItemFrameRendererMixin {

    private static final float ITEM_SCALE = 0.5f;

    @WrapOperation(method = "render(Lnet/minecraft/world/entity/decoration/ItemFrame;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderStatic(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"))
    private void wanderersJournal$renderScrap(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context, int light, int overlay, PoseStack poseStack, MultiBufferSource buffers, Level level, int seed, Operation<Void> original, @Local(argsOnly = true) ItemFrame frame, @Local(argsOnly = true) int packedLight) {
        poseStack.pushPose();
        poseStack.scale(1.0f / ITEM_SCALE, 1.0f / ITEM_SCALE, 1.0f / ITEM_SCALE);
        boolean drawn = ScrapFrames.render(frame, stack, poseStack, buffers, packedLight);
        poseStack.popPose();
        if (!drawn) original.call(renderer, stack, context, light, overlay, poseStack, buffers, level, seed);
    }
}
