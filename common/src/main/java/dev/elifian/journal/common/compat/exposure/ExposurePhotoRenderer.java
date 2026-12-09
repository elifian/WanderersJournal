//#file-if MC < 26.1
package dev.elifian.journal.common.compat.exposure;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mortuusars.exposure.ExposureClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;

final class ExposurePhotoRenderer {

    private static final int FULL_BRIGHT = 15728880;
    private static final int OPAQUE = 255;

    private ExposurePhotoRenderer() {
    }

    static void render(GuiGraphics graphics, ItemStack stack, int x, int y, int size) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        PoseStack pose = graphics.pose();
        graphics.flush();
        RenderSystem.disableDepthTest();
        pose.pushPose();
        pose.translate(x, y, 0.0f);
        pose.scale(size, size, 1.0f);
        ExposureClient.photographRenderer().render(stack, true, false, pose, buffers, FULL_BRIGHT, OPAQUE, OPAQUE, OPAQUE, OPAQUE);
        buffers.endBatch();
        RenderSystem.clear(GlConst.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        pose.popPose();
        RenderSystem.enableDepthTest();
    }
}
