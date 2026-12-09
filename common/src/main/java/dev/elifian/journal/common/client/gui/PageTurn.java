package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.render.GpuQuads;
//$$ import dev.elifian.journal.common.client.render.GuiSplits;
//$$ import dev.elifian.journal.common.client.render.JournalPipelines;
//$$ import net.minecraft.client.gui.render.TextureSetup;
//$$ import net.minecraft.util.ARGB;
//#else
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
//#endif

final class PageTurn {

    private static final int STRIPS = 24;
    private static final float SECONDS = 0.55f;
    private static final float CHAINED_SECONDS = 0.3f;
    private static final float LAG = 0.55f;
    private static final float WAVE = 0.3f;
    private static final float BULGE = 0.03f;
    private static final float MAX_SHADE = 0.5f;
    private static final float CREASE_SHADE = 0.3f;
    private static final float BACK_SHADE = 0.07f;
    private static final float SHADOW_ALPHA = 0.22f;
    private static final float SHADOW_WIDTH = 10.0f;
    private static final float INK_R = 0x1E / 255.0f;
    private static final float INK_G = 0x10 / 255.0f;
    private static final float INK_B = 0x08 / 255.0f;

    private final Tween turn = new Tween();
    private final float[] edges = new float[STRIPS + 1];
    private final float[] cosines = new float[STRIPS];
    private final float[] bulges = new float[STRIPS + 1];
    private @Nullable RenderTarget shown;
    private @Nullable RenderTarget previous;
    private boolean captured;
    private int direction;

    void invalidate() {
        captured = false;
        turn.stop();
    }

    void close() {
        invalidate();
        if (shown != null) shown.destroyBuffers();
        if (previous != null) previous.destroyBuffers();
        shown = null;
        previous = null;
    }

    void start(int side) {
        if (!captured) return;
        RenderTarget swap = previous;
        previous = shown;
        shown = swap;
        direction = side;
        turn.start(turn.running() ? CHAINED_SECONDS : SECONDS);
    }

    boolean turning() {
        return turn.running();
    }

    void render(GuiGraphics graphics, JournalLayout layout) {
        if (!turn.running() || previous == null || shown == null) return;
        Area leaf = layout.leafArt();
        int spine = layout.spineX();
        float progress = turn.value(Tween.Ease.QUAD_IN_OUT);
        float lift = Mth.sin(progress * Mth.PI);
        float envelope = lift * lift * (3.0f - 2.0f * lift);
        float length = direction > 0 ? leaf.right() - spine : spine - leaf.x();
        float strip = length / STRIPS;
        edges[0] = spine;
        for (int i = 0; i < STRIPS; i++) {
            cosines[i] = Mth.cos(angle(progress, envelope, (i + 0.5f) / STRIPS));
            edges[i + 1] = edges[i] + direction * strip * cosines[i];
        }
        for (int i = 0; i <= STRIPS; i++) bulges[i] = bulge(progress, envelope, (float) i / STRIPS);
        draw(graphics, previous, shown, leaf, spine, strip, envelope);
    }

    private static float angle(float progress, float envelope, float reach) {
        float lag = LAG * envelope * (float) Math.pow(reach, 1.3);
        float wave = WAVE * envelope * (float) Math.pow(reach, 1.5) * Mth.sin(Mth.TWO_PI * (1.2f * reach - 2.0f * progress));
        return Math.clamp(Mth.PI * progress - lag + wave, 0.0f, Mth.PI);
    }

    private static float bulge(float progress, float envelope, float reach) {
        return 1.0f + BULGE * envelope * Mth.sin(angle(progress, envelope, reach)) * (0.4f + 0.6f * reach);
    }

//#if MC >= 26.1
    //$$ void capture(GuiGraphics graphics, JournalLayout layout) {
        //$$ Area region = layout.toWindow(layout.leafArt());
        //$$ RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        //$$ RenderTarget target = shown = RenderTargets.sized(shown, region.width(), region.height(), false);
        //$$ GuiSplits.split(graphics, () -> copy(main, target, region));
        //$$ captured = true;
    //$$ }
//$$
    //$$ private static void copy(RenderTarget main, RenderTarget target, Area region) {
        //$$ RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(main.getColorTexture(), target.getColorTexture(), 0, 0, 0, region.x(), main.height - region.bottom(), region.width(), region.height());
    //$$ }
//$$
    //$$ private void draw(GuiGraphics graphics, RenderTarget previous, RenderTarget shown, Area leaf, int spine, float strip, float envelope) {
        //$$ GpuQuads front = new GpuQuads(JournalPipelines.PAGE, TextureSetup.singleTexture(previous.getColorTextureView(), JournalPipelines.linear()));
        //$$ float staticLeft = direction > 0 ? leaf.x() : spine;
        //$$ float staticRight = direction > 0 ? spine : leaf.right();
        //$$ quad(front, leaf, staticLeft, staticRight, staticLeft, staticRight, 1.0f, 1.0f, 0.0f);
        //$$ strips(front, leaf, spine, strip, envelope, false);
        //$$ front.submit(graphics);
        //$$ shadow(graphics, leaf, spine, envelope);
        //$$ GpuQuads back = new GpuQuads(JournalPipelines.PAGE, TextureSetup.singleTexture(shown.getColorTextureView(), JournalPipelines.linear()));
        //$$ strips(back, leaf, spine, strip, envelope, true);
        //$$ if (!back.isEmpty()) back.submit(graphics);
    //$$ }
//$$
    //$$ private void strips(GpuQuads quads, Area leaf, int spine, float strip, float envelope, boolean backs) {
        //$$ for (int i = 0; i < STRIPS; i++) {
            //$$ float cosine = cosines[i];
            //$$ if (cosine < 0.0f != backs) continue;
            //$$ float side = backs ? -direction : direction;
            //$$ float shade = Math.min(MAX_SHADE, CREASE_SHADE * (float) Math.pow(1.0f - Math.abs(cosine), 1.2) + (backs ? BACK_SHADE * envelope : 0.0f));
            //$$ quad(quads, leaf, edges[i], edges[i + 1], spine + side * strip * i, spine + side * strip * (i + 1), bulges[i], bulges[i + 1], shade);
        //$$ }
    //$$ }
//$$
    //$$ private static void quad(GpuQuads quads, Area leaf, float x0, float x1, float source0, float source1, float bulge0, float bulge1, float shade) {
        //$$ float centre = leaf.y() + leaf.height() / 2.0f;
        //$$ float half = leaf.height() / 2.0f;
        //$$ float u0 = (source0 - leaf.x()) / leaf.width();
        //$$ float u1 = (source1 - leaf.x()) / leaf.width();
        //$$ int color = ARGB.colorFromFloat(1.0f, Mth.lerp(shade, 1.0f, INK_R), Mth.lerp(shade, 1.0f, INK_G), Mth.lerp(shade, 1.0f, INK_B));
        //$$ quads.vertex(x0, centre - half * bulge0, u0, 1.0f, color);
        //$$ quads.vertex(x0, centre + half * bulge0, u0, 0.0f, color);
        //$$ quads.vertex(x1, centre + half * bulge1, u1, 0.0f, color);
        //$$ quads.vertex(x1, centre - half * bulge1, u1, 1.0f, color);
    //$$ }
//$$
    //$$ private void shadow(GuiGraphics graphics, Area leaf, int spine, float envelope) {
        //$$ float tip = edges[STRIPS];
        //$$ float outward = tip >= spine ? 1.0f : -1.0f;
        //$$ float end = Math.clamp(tip + outward * SHADOW_WIDTH, leaf.x(), leaf.right());
        //$$ if (end == tip) return;
        //$$ int solid = ARGB.colorFromFloat(SHADOW_ALPHA * envelope, INK_R, INK_G, INK_B);
        //$$ int clear = ARGB.colorFromFloat(0.0f, INK_R, INK_G, INK_B);
        //$$ GpuQuads quads = new GpuQuads(JournalPipelines.GUI, TextureSetup.noTexture());
        //$$ quads.vertex(tip, leaf.y(), 0.0f, 0.0f, solid);
        //$$ quads.vertex(tip, leaf.bottom(), 0.0f, 0.0f, solid);
        //$$ quads.vertex(end, leaf.bottom(), 0.0f, 0.0f, clear);
        //$$ quads.vertex(end, leaf.y(), 0.0f, 0.0f, clear);
        //$$ quads.submit(graphics);
    //$$ }
//#else
    void capture(GuiGraphics graphics, JournalLayout layout) {
        graphics.flush();
        Area region = layout.toWindow(layout.leafArt());
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        shown = RenderTargets.sized(shown, region.width(), region.height(), false, GlConst.GL_LINEAR);
        int bottom = main.height - region.bottom();
        GlStateManager._glBindFramebuffer(GlConst.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GlConst.GL_DRAW_FRAMEBUFFER, shown.frameBufferId);
        GlStateManager._glBlitFrameBuffer(region.x(), bottom, region.right(), bottom + region.height(), 0, 0, region.width(), region.height(), GlConst.GL_COLOR_BUFFER_BIT, GlConst.GL_NEAREST);
        shown.bindWrite(false);
        RenderSystem.colorMask(false, false, false, true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 1.0f);
        RenderSystem.clear(GlConst.GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.colorMask(true, true, true, true);
        main.bindWrite(true);
        captured = true;
    }

    private void draw(GuiGraphics graphics, RenderTarget previous, RenderTarget shown, Area leaf, int spine, float strip, float envelope) {
        graphics.flush();
        Matrix4f pose = graphics.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, previous.getColorTextureId());
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float staticLeft = direction > 0 ? leaf.x() : spine;
        float staticRight = direction > 0 ? spine : leaf.right();
        quad(buffer, pose, leaf, staticLeft, staticRight, staticLeft, staticRight, 1.0f, 1.0f, 0.0f);
        strips(buffer, pose, leaf, spine, strip, envelope, false);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        shadow(pose, leaf, spine, envelope);
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, shown.getColorTextureId());
        BufferBuilder back = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        strips(back, pose, leaf, spine, strip, envelope, true);
        MeshData mesh = back.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    private void strips(BufferBuilder buffer, Matrix4f pose, Area leaf, int spine, float strip, float envelope, boolean backs) {
        for (int i = 0; i < STRIPS; i++) {
            float cosine = cosines[i];
            if (cosine < 0.0f != backs) continue;
            float side = backs ? -direction : direction;
            float shade = Math.min(MAX_SHADE, CREASE_SHADE * (float) Math.pow(1.0f - Math.abs(cosine), 1.2) + (backs ? BACK_SHADE * envelope : 0.0f));
            quad(buffer, pose, leaf, edges[i], edges[i + 1], spine + side * strip * i, spine + side * strip * (i + 1), bulges[i], bulges[i + 1], shade);
        }
    }

    private static void quad(BufferBuilder buffer, Matrix4f pose, Area leaf, float x0, float x1, float source0, float source1, float bulge0, float bulge1, float shade) {
        float centre = leaf.y() + leaf.height() / 2.0f;
        float half = leaf.height() / 2.0f;
        float u0 = (source0 - leaf.x()) / leaf.width();
        float u1 = (source1 - leaf.x()) / leaf.width();
        float red = Mth.lerp(shade, 1.0f, INK_R);
        float green = Mth.lerp(shade, 1.0f, INK_G);
        float blue = Mth.lerp(shade, 1.0f, INK_B);
        buffer.addVertex(pose, x0, centre - half * bulge0, 0.0f).setUv(u0, 1.0f).setColor(red, green, blue, 1.0f);
        buffer.addVertex(pose, x0, centre + half * bulge0, 0.0f).setUv(u0, 0.0f).setColor(red, green, blue, 1.0f);
        buffer.addVertex(pose, x1, centre + half * bulge1, 0.0f).setUv(u1, 0.0f).setColor(red, green, blue, 1.0f);
        buffer.addVertex(pose, x1, centre - half * bulge1, 0.0f).setUv(u1, 1.0f).setColor(red, green, blue, 1.0f);
    }

    private void shadow(Matrix4f pose, Area leaf, int spine, float envelope) {
        float tip = edges[STRIPS];
        float outward = tip >= spine ? 1.0f : -1.0f;
        float end = Math.clamp(tip + outward * SHADOW_WIDTH, leaf.x(), leaf.right());
        if (end == tip) return;
        float alpha = SHADOW_ALPHA * envelope;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(pose, tip, leaf.y(), 0.0f).setColor(INK_R, INK_G, INK_B, alpha);
        buffer.addVertex(pose, tip, leaf.bottom(), 0.0f).setColor(INK_R, INK_G, INK_B, alpha);
        buffer.addVertex(pose, end, leaf.bottom(), 0.0f).setColor(INK_R, INK_G, INK_B, 0.0f);
        buffer.addVertex(pose, end, leaf.y(), 0.0f).setColor(INK_R, INK_G, INK_B, 0.0f);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
//#endif
}
