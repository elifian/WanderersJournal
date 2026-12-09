package dev.elifian.journal.common.client.gui;

//#if MC >= 26.1
//$$ import com.mojang.blaze3d.pipeline.RenderPipeline;
//$$ import com.mojang.blaze3d.pipeline.RenderTarget;
//$$ import com.mojang.blaze3d.textures.GpuSampler;
//$$ import dev.elifian.journal.common.client.render.GpuQuads;
//$$ import net.minecraft.client.gui.GuiGraphics;
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#else
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
//#endif

//#if MC >= 26.1
//$$ public final class TargetQuad {
//$$
    //$$ private TargetQuad() {
    //$$ }
//$$
    //$$ public static void blit(GuiGraphics graphics, RenderPipeline pipeline, RenderTarget target, GpuSampler sampler, float x, float y, float width, float height, int color) {
        //$$ quad(new GpuQuads(pipeline, TextureSetup.singleTexture(target.getColorTextureView(), sampler)), x, y, width, height, color).submit(graphics);
    //$$ }
//$$
    //$$ public static GpuQuads quad(GpuQuads quads, float x, float y, float width, float height, int color) {
        //$$ return quads.quad(x, y, x + width, y + height, 0.0f, 1.0f, 1.0f, 0.0f, color);
    //$$ }
//$$ }
//#else
public final class TargetQuad {

    private static ShaderInstance shader;

    private TargetQuad() {
    }

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
    }

    /** Shows a render target's colour through the journal's copy of {@code position_tex}: GUI resource packs rewrite the vanilla one and move or drop these quads. */
    public static void blit(Matrix4f pose, RenderTarget target, float x, float y, float width, float height) {
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, target.getColorTextureId());
        draw(pose, x, y, width, height);
    }

    public static void draw(Matrix4f pose, float x, float y, float width, float height) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(pose, x, y, 0.0f).setUv(0.0f, 1.0f);
        buffer.addVertex(pose, x, y + height, 0.0f).setUv(0.0f, 0.0f);
        buffer.addVertex(pose, x + width, y + height, 0.0f).setUv(1.0f, 0.0f);
        buffer.addVertex(pose, x + width, y, 0.0f).setUv(1.0f, 1.0f);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
//#endif
