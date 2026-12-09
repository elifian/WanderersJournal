//#file-if MC >= 26.1
package dev.elifian.journal.common.client.render;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;
//#if MC >= 26.4
import com.mojang.renderpearl.api.commands.GpuFence;
import net.minecraft.client.renderer.RenderPassLayouts;
//#endif
//#if MC >= 26.2
import java.util.Optional;
//#else
//$$ import java.util.OptionalInt;
//#endif

public final class TargetPass {

    private static final float DEPTH = 10000.0f;
    private static final int UNIFORM_RING = 1 << 16;
    private static final Vector4f WHITE = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
//#if MC >= 26.2
    private static final Vector4f TRANSPARENT = new Vector4f(0.0f, 0.0f, 0.0f, 0.0f);
//#endif

    private static @Nullable GpuBuffer uniforms;
    private static int cursor;

    private final RenderTarget target;
    private final ScreenRectangle scissor;
    private final GpuBufferSlice projection;

    public TargetPass(RenderTarget target, float left, float right, float bottom, float top) {
        this(target, new ScreenRectangle(0, 0, target.width, target.height), left, right, bottom, top);
    }

    public TargetPass(RenderTarget target, ScreenRectangle scissor, float left, float right, float bottom, float top) {
        Matrix4f matrix = new Matrix4f().setOrtho(left, right, bottom, top, -DEPTH, DEPTH);
        this.target = target;
        this.scissor = scissor;
        this.projection = uniform(64, builder -> builder.putMat4f(matrix));
    }

    public static Uniform uniform(String name, int size, Consumer<Std140Builder> writer) {
        return new Uniform(name, uniform(size, writer));
    }

    public static NativeImage read(RenderTarget target, int x, int y, int width, int height) {
        GpuDevice device = RenderSystem.getDevice();
        CommandEncoder encoder = device.createCommandEncoder();
        NativeImage image = new NativeImage(width, height, false);
        try (GpuBuffer buffer = device.createBuffer(() -> "Wanderer's Journal readback", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, (long) width * height * 4)) {
            copy(encoder, target, buffer, x, y, width, height);
//#if MC >= 26.2
            try (GpuBufferSlice.MappedView view = buffer.map(true, false)) {
//#else
            //$$ try (GpuBuffer.MappedView view = encoder.mapBuffer(buffer, true, false)) {
//#endif
                for (int row = 0; row < height; row++) {
                    for (int column = 0; column < width; column++) image.setPixelABGR(column, height - 1 - row, view.data().getInt((column + row * width) * 4));
                }
            }
        }
        return image;
    }

    public void draw(GpuQuads quads, Uniform... blocks) {
        try (MeshData mesh = quads.build()) {
            if (mesh == null) return;
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
//#if MC >= 26.4
            GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(mesh.vertexBuffer(), quads.pipeline().getVertexFormatBinding(0).getVertexSize(), GpuBuffer.USAGE_VERTEX);
//#elseif MC >= 26.2
            //$$ GpuBufferSlice vertices = encoder.transientMemory().uploadGpu(mesh.vertexBuffer(), mesh.drawState().format().getVertexSize(), GpuBuffer.USAGE_VERTEX);
//#else
            //$$ GpuBuffer vertices = quads.pipeline().getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
//#endif
//#if MC >= 26.2
            RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(mesh.drawState().primitiveTopology());
//#else
            //$$ RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(mesh.drawState().mode());
//#endif
            GpuBuffer indexBuffer = indices.getBuffer(mesh.drawState().indexCount());
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), WHITE, new Vector3f(), new Matrix4f());
            TextureSetup textures = quads.textures();
//#if MC >= 26.4
            try (RenderPass pass = encoder.createRenderPass(() -> "Wanderer's Journal target", target.hasDepth() ? RenderPassLayouts.COLOR_DEPTH : RenderPassLayouts.COLOR_ONLY, target.getColorTextureView(), Optional.empty(), target.hasDepth() ? target.getDepthTextureView() : null, OptionalDouble.empty())) {
//#elseif MC >= 26.2
            //$$ try (RenderPass pass = encoder.createRenderPass(() -> "Wanderer's Journal target", target.getColorTextureView(), Optional.empty(), target.hasDepth() ? target.getDepthTextureView() : null, OptionalDouble.empty())) {
//#else
            //$$ try (RenderPass pass = encoder.createRenderPass(() -> "Wanderer's Journal target", target.getColorTextureView(), OptionalInt.empty(), target.hasDepth() ? target.getDepthTextureView() : null, OptionalDouble.empty())) {
//#endif
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("Projection", projection);
                pass.setUniform("DynamicTransforms", transforms);
                for (Uniform block : blocks) pass.setUniform(block.name(), block.slice());
//#if MC >= 26.4
                pass.setPipeline(RenderSystem.getCompiledPipeline(quads.pipeline(), pass.activeSubpass()));
//#elseif MC >= 26.3
                //$$ pass.setPipeline(RenderSystem.getCompiledPipeline(quads.pipeline()));
//#else
                //$$ pass.setPipeline(quads.pipeline());
//#endif
                pass.enableScissor(scissor.left(), scissor.top(), scissor.width(), scissor.height());
                bindTextures(pass, textures);
                pass.setVertexBuffer(0, vertices);
                pass.setIndexBuffer(indexBuffer, indices.type());
//#if MC >= 26.2
                pass.drawIndexed(mesh.drawState().indexCount(), 1, 0, 0, 0);
//#else
                //$$ pass.drawIndexed(0, 0, mesh.drawState().indexCount(), 1);
//#endif
            }
        }
    }

    private static GpuBufferSlice uniform(int size, Consumer<Std140Builder> writer) {
        GpuDevice device = RenderSystem.getDevice();
        if (uniforms == null) uniforms = device.createBuffer(() -> "Wanderer's Journal uniforms", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, UNIFORM_RING);
//#if MC >= 26.2
        int span = Mth.roundToward(size, device.getDeviceInfo().limits().minUniformOffsetAlignment());
//#else
        //$$ int span = Mth.roundToward(size, device.getUniformOffsetAlignment());
//#endif
        if (cursor + span > UNIFORM_RING) cursor = 0;
        GpuBufferSlice slice = uniforms.slice(cursor, size);
        cursor += span;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            Std140Builder builder = Std140Builder.onStack(stack, size);
            writer.accept(builder);
            device.createCommandEncoder().writeToBuffer(slice, builder.get());
        }
        return slice;
    }

    public record Uniform(String name, GpuBufferSlice slice) {
    }

//#if MC >= 26.2
    public static void clear(RenderTarget target) {
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        if (target.hasDepth()) encoder.clearColorAndDepthTextures(target.getColorTexture(), TRANSPARENT, target.getDepthTexture(), 0.0);
        else encoder.clearColorTexture(target.getColorTexture(), TRANSPARENT);
    }
//#else
    //$$ public static void clear(RenderTarget target) {
        //$$ CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        //$$ if (target.hasDepth()) encoder.clearColorAndDepthTextures(target.getColorTexture(), 0, target.getDepthTexture(), 1.0);
        //$$ else encoder.clearColorTexture(target.getColorTexture(), 0);
    //$$ }
//#endif

//#if MC >= 26.3
    private static void bindTextures(RenderPass pass, TextureSetup textures) {
        if (textures.texure0() != null) pass.setUniform("Sampler0", textures.texure0(), textures.sampler0());
        if (textures.texure1() != null) pass.setUniform("Sampler1", textures.texure1(), textures.sampler1());
        if (textures.texure2() != null) pass.setUniform("Sampler2", textures.texure2(), textures.sampler2());
    }
//#else
    //$$ private static void bindTextures(RenderPass pass, TextureSetup textures) {
        //$$ if (textures.texure0() != null) pass.bindTexture("Sampler0", textures.texure0(), textures.sampler0());
        //$$ if (textures.texure1() != null) pass.bindTexture("Sampler1", textures.texure1(), textures.sampler1());
        //$$ if (textures.texure2() != null) pass.bindTexture("Sampler2", textures.texure2(), textures.sampler2());
    //$$ }
//#endif

//#if MC >= 26.4
    private static void copy(CommandEncoder encoder, RenderTarget target, GpuBuffer buffer, int x, int y, int width, int height) {
        encoder.copyTextureToBuffer(target.getColorTexture(), buffer, 0L, 0, x, y, width, height);
        try (GpuFence fence = encoder.createFence()) {
            encoder.submit();
            fence.awaitCompletion(GpuFence.NO_TIMEOUT);
        }
    }
//#else
    //$$ private static void copy(CommandEncoder encoder, RenderTarget target, GpuBuffer buffer, int x, int y, int width, int height) {
        //$$ encoder.copyTextureToBuffer(target.getColorTexture(), buffer, 0L, () -> {}, 0, x, y, width, height);
    //$$ }
//#endif
}
