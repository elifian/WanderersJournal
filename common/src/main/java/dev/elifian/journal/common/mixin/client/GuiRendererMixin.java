//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.elifian.journal.common.client.render.GuiSplits;
import dev.elifian.journal.common.client.render.GuiTarget;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#if MC >= 26.2
import net.minecraft.client.renderer.StagedVertexBuffer;
//#else
//$$ import com.mojang.renderpearl.api.buffers.GpuBuffer;
//$$ import com.mojang.blaze3d.pipeline.RenderPipeline;
//$$ import com.mojang.blaze3d.vertex.BufferBuilder;
//$$ import com.mojang.blaze3d.vertex.VertexFormat;
//$$ import net.minecraft.client.gui.navigation.ScreenRectangle;
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#endif

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {

//#if MC >= 26.2
    @Shadow
    @Final
    private List<?> draws;

    @Shadow
    private StagedVertexBuffer.@Nullable Draw previousDraw;

    @Shadow
    protected abstract void executeDrawRange(Supplier<String> label, RenderTarget mainRenderTarget, GpuBufferSlice dynamicTransforms, int startIndex, int endIndex);

    @ModifyExpressionValue(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;mainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
    private RenderTarget wanderersJournal$offscreenTarget(RenderTarget main) {
        return GuiTarget.target(main);
    }

    @Inject(method = "addElementToMesh", at = @At("HEAD"), cancellable = true)
    private void wanderersJournal$markSplit(GuiElementRenderState element, CallbackInfo callback) {
        if (!GuiSplits.isMarker(element)) return;
        previousDraw = null;
        GuiSplits.mark(element, draws.size());
        callback.cancel();
    }

    @Inject(method = "executeDrawRange", at = @At("HEAD"), cancellable = true)
    private void wanderersJournal$runSplits(Supplier<String> label, RenderTarget mainRenderTarget, GpuBufferSlice dynamicTransforms, int startIndex, int endIndex, CallbackInfo callback) {
        int split = GuiSplits.next(endIndex);
        if (split < 0) return;
        callback.cancel();
        int cursor = startIndex;
        while (split >= 0) {
            int boundary = Math.max(cursor, split);
            if (boundary > cursor) executeDrawRange(label, mainRenderTarget, dynamicTransforms, cursor, boundary);
            GuiSplits.run();
            cursor = boundary;
            split = GuiSplits.next(endIndex);
        }
        if (cursor < endIndex) executeDrawRange(label, mainRenderTarget, dynamicTransforms, cursor, endIndex);
    }

    @Inject(method = "draw", at = @At("RETURN"))
    private void wanderersJournal$finishSplits(CallbackInfo callback) {
        GuiSplits.finish();
    }
//#else
    //$$ @Shadow
    //$$ @Final
    //$$ private List<?> meshesToDraw;
//$$
    //$$ @Shadow
    //$$ private @Nullable BufferBuilder bufferBuilder;
//$$
    //$$ @Shadow
    //$$ private @Nullable RenderPipeline previousPipeline;
//$$
    //$$ @Shadow
    //$$ private @Nullable TextureSetup previousTextureSetup;
//$$
    //$$ @Shadow
    //$$ private @Nullable ScreenRectangle previousScissorArea;
//$$
    //$$ @Shadow
    //$$ protected abstract void recordMesh(BufferBuilder bufferBuilder, RenderPipeline pipeline, TextureSetup textureSetup, @Nullable ScreenRectangle scissorArea);
//$$
    //$$ @Shadow
    //$$ protected abstract void executeDrawRange(Supplier<String> label, RenderTarget mainRenderTarget, GpuBufferSlice fogBuffer, GpuBufferSlice dynamicTransforms, GpuBuffer indexBuffer, VertexFormat.IndexType indexType, int startIndex, int endIndex);
//$$
    //$$ @ModifyExpressionValue(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;gameRenderer.mainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
    //$$ private RenderTarget wanderersJournal$offscreenTarget(RenderTarget main) {
        //$$ return GuiTarget.target(main);
    //$$ }
//$$
    //$$ @Inject(method = "addElementToMesh", at = @At("HEAD"), cancellable = true)
    //$$ private void wanderersJournal$markSplit(GuiElementRenderState element, CallbackInfo callback) {
        //$$ if (!GuiSplits.isMarker(element)) return;
        //$$ if (bufferBuilder != null) recordMesh(bufferBuilder, previousPipeline, previousTextureSetup, previousScissorArea);
        //$$ bufferBuilder = null;
        //$$ previousPipeline = null;
        //$$ GuiSplits.mark(element, meshesToDraw.size());
        //$$ callback.cancel();
    //$$ }
//$$
    //$$ @Inject(method = "executeDrawRange", at = @At("HEAD"), cancellable = true)
    //$$ private void wanderersJournal$runSplits(Supplier<String> label, RenderTarget mainRenderTarget, GpuBufferSlice fogBuffer, GpuBufferSlice dynamicTransforms, GpuBuffer indexBuffer, VertexFormat.IndexType indexType, int startIndex, int endIndex, CallbackInfo callback) {
        //$$ int split = GuiSplits.next(endIndex);
        //$$ if (split < 0) return;
        //$$ callback.cancel();
        //$$ int cursor = startIndex;
        //$$ while (split >= 0) {
            //$$ int boundary = Math.max(cursor, split);
            //$$ if (boundary > cursor) executeDrawRange(label, mainRenderTarget, fogBuffer, dynamicTransforms, indexBuffer, indexType, cursor, boundary);
            //$$ GuiSplits.run();
            //$$ cursor = boundary;
            //$$ split = GuiSplits.next(endIndex);
        //$$ }
        //$$ if (cursor < endIndex) executeDrawRange(label, mainRenderTarget, fogBuffer, dynamicTransforms, indexBuffer, indexType, cursor, endIndex);
    //$$ }
//$$
    //$$ @Inject(method = "draw", at = @At("RETURN"))
    //$$ private void wanderersJournal$finishSplits(GpuBufferSlice fogBuffer, CallbackInfo callback) {
        //$$ GuiSplits.finish();
    //$$ }
//#endif
}
