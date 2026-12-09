//#file-if MC >= 26.1
package dev.elifian.journal.common.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
//#if MC >= 26.2
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
//#else
//$$ import com.mojang.blaze3d.vertex.Tesselator;
//#endif
//#if MC >= 26.4
import net.minecraft.client.gui.GuiPipeline;
//#endif

public final class GpuQuads {

    private static final int STRIDE = 10;
//#if MC >= 26.2
    private static final ByteBufferBuilder BYTES = new ByteBufferBuilder(1 << 18);
//#endif

    private final RenderPipeline pipeline;
    private final TextureSetup textures;
    private int[] vertices = new int[STRIDE * 4];
    private int size;

    public GpuQuads(RenderPipeline pipeline, TextureSetup textures) {
        this.pipeline = pipeline;
        this.textures = textures;
    }

    public RenderPipeline pipeline() {
        return pipeline;
    }

    public TextureSetup textures() {
        return textures;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public GpuQuads vertex(float x, float y, float u, float v, int color) {
        return vertex(x, y, u, v, color, 0, 0, 0.0f, 0.0f, 0.0f);
    }

    public GpuQuads vertex(float x, float y, float u, float v, int color, int uv1, int uv2, float normalX, float normalY, float normalZ) {
        if (size + STRIDE > vertices.length) vertices = Arrays.copyOf(vertices, vertices.length * 2);
        vertices[size] = Float.floatToRawIntBits(x);
        vertices[size + 1] = Float.floatToRawIntBits(y);
        vertices[size + 2] = Float.floatToRawIntBits(u);
        vertices[size + 3] = Float.floatToRawIntBits(v);
        vertices[size + 4] = color;
        vertices[size + 5] = uv1;
        vertices[size + 6] = uv2;
        vertices[size + 7] = Float.floatToRawIntBits(normalX);
        vertices[size + 8] = Float.floatToRawIntBits(normalY);
        vertices[size + 9] = Float.floatToRawIntBits(normalZ);
        size += STRIDE;
        return this;
    }

    public GpuQuads quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int color) {
        vertex(x0, y0, u0, v0, color);
        vertex(x0, y1, u0, v1, color);
        vertex(x1, y1, u1, v1, color);
        return vertex(x1, y0, u1, v0, color);
    }

    public void submit(GuiGraphicsExtractor graphics) {
        if (size == 0) return;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ElementSink sink = (ElementSink) graphics;
        ScreenRectangle scissor = sink.wanderersJournal$scissor();
//#if MC >= 26.4
        sink.wanderersJournal$submit(new Element(JournalPipelines.gui(pipeline), textures, Arrays.copyOf(vertices, size), pose, scissor, bounds(pose, scissor)));
//#else
        //$$ sink.wanderersJournal$submit(new Element(pipeline, textures, Arrays.copyOf(vertices, size), pose, scissor, bounds(pose, scissor)));
//#endif
    }

    @Nullable MeshData build() {
//#if MC >= 26.2
        BufferBuilder buffer = new BufferBuilder(BYTES, pipeline.getPrimitiveTopology(), pipeline.getVertexFormatBinding(0));
//#else
        //$$ BufferBuilder buffer = Tesselator.getInstance().begin(pipeline.getVertexFormatMode(), pipeline.getVertexFormat());
//#endif
        for (int i = 0; i < size; i += STRIDE) write(vertices, i, buffer.addVertex(Float.intBitsToFloat(vertices[i]), Float.intBitsToFloat(vertices[i + 1]), 0.0f));
        return buffer.build();
    }

    private @Nullable ScreenRectangle bounds(Matrix3x2f pose, @Nullable ScreenRectangle scissor) {
        float left = Float.POSITIVE_INFINITY;
        float top = Float.POSITIVE_INFINITY;
        float right = Float.NEGATIVE_INFINITY;
        float bottom = Float.NEGATIVE_INFINITY;
        for (int i = 0; i < size; i += STRIDE) {
            float x = Float.intBitsToFloat(vertices[i]);
            float y = Float.intBitsToFloat(vertices[i + 1]);
            left = Math.min(left, x);
            top = Math.min(top, y);
            right = Math.max(right, x);
            bottom = Math.max(bottom, y);
        }
        int x0 = (int) Math.floor(left);
        int y0 = (int) Math.floor(top);
        ScreenRectangle bounds = new ScreenRectangle(x0, y0, (int) Math.ceil(right) - x0, (int) Math.ceil(bottom) - y0).transformMaxBounds(pose);
        return scissor != null ? scissor.intersection(bounds) : bounds;
    }

    private static void write(int[] vertices, int i, VertexConsumer vertex) {
        vertex.setUv(Float.intBitsToFloat(vertices[i + 2]), Float.intBitsToFloat(vertices[i + 3]))
                .setColor(vertices[i + 4])
                .setUv1(vertices[i + 5] & 0xFFFF, vertices[i + 5] >>> 16)
                .setUv2(vertices[i + 6] & 0xFFFF, vertices[i + 6] >>> 16)
                .setNormal(Float.intBitsToFloat(vertices[i + 7]), Float.intBitsToFloat(vertices[i + 8]), Float.intBitsToFloat(vertices[i + 9]));
    }

//#if MC >= 26.4
    private record Element(GuiPipeline pipeline, TextureSetup textureSetup, int[] vertices, Matrix3x2f pose, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements GuiElementRenderState {
//#else
    //$$ private record Element(RenderPipeline pipeline, TextureSetup textureSetup, int[] vertices, Matrix3x2f pose, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements GuiElementRenderState {
//#endif

        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (int i = 0; i < vertices.length; i += STRIDE) write(vertices, i, consumer.addVertexWith2DPose(pose, Float.intBitsToFloat(vertices[i]), Float.intBitsToFloat(vertices[i + 1])));
        }
    }
}
