package dev.elifian.journal.common.client.gui;

//#if MC >= 26.1
//$$ import dev.elifian.journal.common.api.JournalPalette;
//$$ import dev.elifian.journal.common.client.render.GpuQuads;
//$$ import dev.elifian.journal.common.client.render.ImageTextures;
//$$ import dev.elifian.journal.common.client.render.JournalPipelines;
//$$ import dev.elifian.journal.common.client.render.TargetPass;
//$$ import java.util.Optional;
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.client.gui.GuiGraphics;
//$$ import net.minecraft.client.gui.render.TextureSetup;
//$$ import net.minecraft.client.renderer.texture.AbstractTexture;
//$$ import net.minecraft.resources.ResourceLocation;
//$$ import net.minecraft.util.ARGB;
//$$ import net.minecraft.util.Mth;
//$$ import org.jetbrains.annotations.Nullable;
//#else
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.elifian.journal.common.api.JournalPalette;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
//#endif

public final class PixelArt {

    private static final float VIVID_GAIN = 2.4f;

    public static int brightened(int argb) {
        int red = Math.min(0xFF, Math.round((argb >> 16 & 0xFF) * VIVID_GAIN));
        int green = Math.min(0xFF, Math.round((argb >> 8 & 0xFF) * VIVID_GAIN));
        int blue = Math.min(0xFF, Math.round((argb & 0xFF) * VIVID_GAIN));
        return argb & 0xFF000000 | red << 16 | green << 8 | blue;
    }

    public static int inkedColor(int argb) {
        float lightness = 0.15f + 0.65f * ((argb >> 16 & 0xFF) * 0.299f + (argb >> 8 & 0xFF) * 0.587f + (argb & 0xFF) * 0.114f) / 0xFF;
        int red = Math.round(Mth.lerp(lightness, JournalPalette.INK >> 16 & 0xFF, JournalPalette.PAPER >> 16 & 0xFF));
        int green = Math.round(Mth.lerp(lightness, JournalPalette.INK >> 8 & 0xFF, JournalPalette.PAPER >> 8 & 0xFF));
        int blue = Math.round(Mth.lerp(lightness, JournalPalette.INK & 0xFF, JournalPalette.PAPER & 0xFF));
        return argb & 0xFF000000 | red << 16 | green << 8 | blue;
    }

//#if MC >= 26.1
    //$$ private static final float REGION_SCALE = 16383.0f;
    //$$ private static final int FLAG = 1 << 14;
    //$$ private static final int FULL_REGION = (int) REGION_SCALE << 16 | (int) REGION_SCALE;
//$$
    //$$ private static boolean inked;
    //$$ private static boolean vivid;
    //$$ private static boolean tinted;
    //$$ private static int tint;
    //$$ private static float red = 1.0f;
    //$$ private static float green = 1.0f;
    //$$ private static float blue = 1.0f;
    //$$ private static float alpha = 1.0f;
//$$
    //$$ private final @Nullable GuiGraphics graphics;
    //$$ private final GpuQuads quads;
    //$$ private final float textureWidth;
    //$$ private final float textureHeight;
    //$$ private int regionLow;
    //$$ private int regionHigh = FULL_REGION;
//$$
    //$$ private PixelArt(@Nullable GuiGraphics graphics, ResourceLocation texture, int textureWidth, int textureHeight) {
        //$$ AbstractTexture loaded = Minecraft.getInstance().getTextureManager().getTexture(texture);
        //$$ this.graphics = graphics;
        //$$ this.quads = new GpuQuads(JournalPipelines.PIXEL_ART, TextureSetup.singleTexture(ImageTextures.view(loaded), ImageTextures.sampler(loaded)));
        //$$ this.textureWidth = textureWidth;
        //$$ this.textureHeight = textureHeight;
    //$$ }
//$$
    //$$ public static void inked(boolean inked) {
        //$$ PixelArt.inked = inked;
    //$$ }
//$$
    //$$ public static void vivid(boolean vivid) {
        //$$ PixelArt.vivid = vivid;
    //$$ }
//$$
    //$$ public static void tint(Optional<Integer> rgb) {
        //$$ tinted = rgb.isPresent();
        //$$ tint = rgb.orElse(0);
    //$$ }
//$$
    //$$ public static void shade(float red, float green, float blue, float alpha) {
        //$$ PixelArt.red = red;
        //$$ PixelArt.green = green;
        //$$ PixelArt.blue = blue;
        //$$ PixelArt.alpha = alpha;
    //$$ }
//$$
    //$$ public static PixelArt begin(GuiGraphics graphics, ResourceLocation texture, int textureWidth, int textureHeight) {
        //$$ return new PixelArt(graphics, texture, textureWidth, textureHeight);
    //$$ }
//$$
    //$$ public static PixelArt begin(ResourceLocation texture, int textureWidth, int textureHeight) {
        //$$ return new PixelArt(null, texture, textureWidth, textureHeight);
    //$$ }
//$$
    //$$ public static void blit(GuiGraphics graphics, ResourceLocation texture, float x, float y, float width, float height, float u, float v, float regionWidth, float regionHeight, int textureWidth, int textureHeight) {
        //$$ PixelArt art = begin(graphics, texture, textureWidth, textureHeight);
        //$$ art.regionLow = packed(u / textureWidth, v / textureHeight);
        //$$ art.regionHigh = packed((u + regionWidth) / textureWidth, (v + regionHeight) / textureHeight);
        //$$ art.quad(x, y, width, height, u, v, regionWidth, regionHeight).end();
    //$$ }
//$$
    //$$ public PixelArt quad(float x, float y, float width, float height, float u, float v, float regionWidth, float regionHeight) {
        //$$ if (width <= 0.0f || height <= 0.0f) return this;
        //$$ float u0 = u / textureWidth;
        //$$ float v0 = v / textureHeight;
        //$$ float u1 = (u + regionWidth) / textureWidth;
        //$$ float v1 = (v + regionHeight) / textureHeight;
        //$$ vertex(x, y, u0, v0);
        //$$ vertex(x, y + height, u0, v1);
        //$$ vertex(x + width, y + height, u1, v1);
        //$$ vertex(x + width, y, u1, v0);
        //$$ return this;
    //$$ }
//$$
    //$$ public void end() {
        //$$ quads.submit(graphics);
    //$$ }
//$$
    //$$ public void end(TargetPass pass) {
        //$$ pass.draw(quads);
    //$$ }
//$$
    //$$ private void vertex(float x, float y, float u, float v) {
        //$$ int low = regionLow | (inked ? FLAG : 0) | (vivid ? FLAG << 16 : 0);
        //$$ int high = regionHigh | (tinted ? FLAG : 0);
        //$$ quads.vertex(x, y, u, v, ARGB.color(Math.round(alpha * 255.0f), tint), low, high, red, green, blue);
    //$$ }
//$$
    //$$ private static int packed(float u, float v) {
        //$$ return Math.round(v * REGION_SCALE) << 16 | Math.round(u * REGION_SCALE);
    //$$ }
//#else
    private static ShaderInstance shader;

    private final Matrix4f pose;
    private final BufferBuilder buffer;
    private final float textureWidth;
    private final float textureHeight;

    private PixelArt(Matrix4f pose, ResourceLocation texture, int textureWidth, int textureHeight) {
        RenderSystem.enableBlend();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(() -> shader);
        shader.safeGetUniform("Region").set(0.0f, 0.0f, 1.0f, 1.0f);
        this.pose = pose;
        this.buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
    }

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
    }

    public static void inked(boolean inked) {
        shader.safeGetUniform("Inked").set(inked ? 1.0f : 0.0f);
    }

    public static void vivid(boolean vivid) {
        shader.safeGetUniform("Vivid").set(vivid ? 1.0f : 0.0f);
    }

    public static void tint(Optional<Integer> rgb) {
        int color = rgb.orElse(0);
        shader.safeGetUniform("Tint").set((color >> 16 & 0xFF) / 255.0f, (color >> 8 & 0xFF) / 255.0f, (color & 0xFF) / 255.0f, rgb.isPresent() ? 1.0f : 0.0f);
    }

    public static PixelArt begin(GuiGraphics graphics, ResourceLocation texture, int textureWidth, int textureHeight) {
        return new PixelArt(graphics.pose().last().pose(), texture, textureWidth, textureHeight);
    }

    public static PixelArt begin(Matrix4f pose, ResourceLocation texture, int textureWidth, int textureHeight) {
        return new PixelArt(pose, texture, textureWidth, textureHeight);
    }

    public static void blit(GuiGraphics graphics, ResourceLocation texture, float x, float y, float width, float height, float u, float v, float regionWidth, float regionHeight, int textureWidth, int textureHeight) {
        PixelArt art = begin(graphics, texture, textureWidth, textureHeight);
        shader.safeGetUniform("Region").set(u / textureWidth, v / textureHeight, (u + regionWidth) / textureWidth, (v + regionHeight) / textureHeight);
        art.quad(x, y, width, height, u, v, regionWidth, regionHeight).end();
    }

    public PixelArt quad(float x, float y, float width, float height, float u, float v, float regionWidth, float regionHeight) {
        if (width <= 0.0f || height <= 0.0f) return this;
        float u0 = u / textureWidth;
        float v0 = v / textureHeight;
        float u1 = (u + regionWidth) / textureWidth;
        float v1 = (v + regionHeight) / textureHeight;
        buffer.addVertex(pose, x, y, 0.0f).setUv(u0, v0);
        buffer.addVertex(pose, x, y + height, 0.0f).setUv(u0, v1);
        buffer.addVertex(pose, x + width, y + height, 0.0f).setUv(u1, v1);
        buffer.addVertex(pose, x + width, y, 0.0f).setUv(u1, v0);
        return this;
    }

    public void end() {
        MeshData mesh = buffer.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
    }
//#endif
}
