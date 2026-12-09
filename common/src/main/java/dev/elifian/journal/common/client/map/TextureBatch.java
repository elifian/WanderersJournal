package dev.elifian.journal.common.client.map;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
//#if MC >= 26.1
//$$ import com.mojang.blaze3d.textures.GpuTextureView;
//$$ import dev.elifian.journal.common.client.render.GpuQuads;
//$$ import dev.elifian.journal.common.client.render.ImageTextures;
//$$ import dev.elifian.journal.common.client.render.JournalPipelines;
//$$ import dev.elifian.journal.common.client.render.TargetPass;
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.client.gui.render.TextureSetup;
//$$ import net.minecraft.client.renderer.texture.AbstractTexture;
//$$ import net.minecraft.client.renderer.texture.TextureManager;
//#else
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
//#endif

final class TextureBatch {

    private static final int QUAD_FLOATS = 8;

    private final ResourceLocation texture;
    private final ResourceLocation objects;
    private final int columns;
    private final int rows;
    private final TextureBatch fill;
    private final Pixels pixels;
    private final FloatArrayList quads = new FloatArrayList();
    private final IntArrayList tints = new IntArrayList();
    private final Map<Grounds, TextureBatch> composed = new HashMap<>();

    TextureBatch(ResourceLocation texture, ResourceLocation objects, int columns, int rows, TextureBatch fill, Pixels pixels) {
        this.texture = texture;
        this.objects = objects;
        this.columns = columns;
        this.rows = rows;
        this.fill = fill;
        this.pixels = pixels;
    }

    ResourceLocation texture() {
        return texture;
    }

    int columns() {
        return columns;
    }

    int rows() {
        return rows;
    }

    TextureBatch fill() {
        return fill;
    }

    Pixels pixels() {
        return pixels;
    }

    TextureBatch composed(Grounds grounds) {
        return composed.computeIfAbsent(grounds, key -> TileTextures.composed(this, key));
    }

    void add(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int tint) {
        quads.add(x0);
        quads.add(y0);
        quads.add(x1);
        quads.add(y1);
        quads.add(u0);
        quads.add(v0);
        quads.add(u1);
        quads.add(v1);
        tints.add(tint);
    }

    record Pixels(int[] abgr, int width) {
    }

    /**
     * Neighbour fills baked into a copy of this sheet: {@code side} and {@code end} show through the open paper of edge quarters,
     * {@code blendSide}, {@code blendEnd} and {@code blendCorner} dither into this fill toward stitched neighbours. Null means none.
     */
    record Grounds(TextureBatch side, TextureBatch end, TextureBatch blendSide, TextureBatch blendEnd, TextureBatch blendCorner) {
    }

//#if MC >= 26.1
    //$$ void draw(TargetPass pass, TargetPass.Uniform clearings, GpuTextureView cutoutMask) {
        //$$ if (quads.isEmpty()) return;
        //$$ TextureManager textures = Minecraft.getInstance().getTextureManager();
        //$$ AbstractTexture tiles = textures.getTexture(texture);
        //$$ AbstractTexture sheet = textures.getTexture(objects);
        //$$ GpuQuads batch = new GpuQuads(JournalPipelines.MAP_TILES, new TextureSetup(ImageTextures.view(tiles), ImageTextures.view(sheet), cutoutMask, ImageTextures.sampler(tiles), ImageTextures.sampler(sheet), JournalPipelines.nearest()));
        //$$ float[] values = quads.elements();
        //$$ int[] colors = tints.elements();
        //$$ for (int i = 0; i < quads.size(); i += QUAD_FLOATS) batch.quad(values[i], values[i + 1], values[i + 2], values[i + 3], values[i + 4], values[i + 5], values[i + 6], values[i + 7], colors[i / QUAD_FLOATS]);
        //$$ pass.draw(batch, clearings, TargetPass.uniform("TileSheet", 16, builder -> builder.putVec2(columns, rows)));
        //$$ quads.clear();
        //$$ tints.clear();
    //$$ }
//#else
    void draw(Matrix4f pose, ShaderInstance shader) {
        if (quads.isEmpty()) return;
        shader.safeGetUniform("Sheet").set((float) columns, (float) rows);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderTexture(1, objects);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] values = quads.elements();
        int[] colors = tints.elements();
        for (int i = 0; i < quads.size(); i += QUAD_FLOATS) {
            float x0 = values[i];
            float y0 = values[i + 1];
            float x1 = values[i + 2];
            float y1 = values[i + 3];
            float u0 = values[i + 4];
            float v0 = values[i + 5];
            float u1 = values[i + 6];
            float v1 = values[i + 7];
            int tint = colors[i / QUAD_FLOATS];
            buffer.addVertex(pose, x0, y0, 0.0f).setUv(u0, v0).setColor(tint);
            buffer.addVertex(pose, x0, y1, 0.0f).setUv(u0, v1).setColor(tint);
            buffer.addVertex(pose, x1, y1, 0.0f).setUv(u1, v1).setColor(tint);
            buffer.addVertex(pose, x1, y0, 0.0f).setUv(u1, v0).setColor(tint);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        quads.clear();
        tints.clear();
    }
//#endif
}
