package dev.elifian.journal.common.client.gui;

import net.minecraft.client.gui.GuiGraphics;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.render.GpuQuads;
//$$ import dev.elifian.journal.common.client.render.JournalPipelines;
//$$ import net.minecraft.client.gui.render.TextureSetup;
//#else
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
//#endif

public final class ColorMesh {

//#if MC >= 26.1
    //$$ private final GpuQuads quads = new GpuQuads(JournalPipelines.GUI, TextureSetup.noTexture());
//$$
    //$$ public ColorMesh(GuiGraphics graphics) {
    //$$ }
//$$
    //$$ public void vertex(float x, float y, int colour) {
        //$$ quads.vertex(x, y, 0.0f, 0.0f, colour);
    //$$ }
//$$
    //$$ public void draw(GuiGraphics graphics) {
        //$$ quads.submit(graphics);
    //$$ }
//#else
    private final Matrix4f pose;
    private final BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

    public ColorMesh(GuiGraphics graphics) {
        graphics.flush();
        pose = graphics.pose().last().pose();
    }

    public void vertex(float x, float y, int colour) {
        buffer.addVertex(pose, x, y, 0.0f).setColor(colour);
    }

    public void draw(GuiGraphics graphics) {
        MeshData mesh = buffer.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
//#endif
}
