//#file-if MC >= 26.1
package dev.elifian.journal.common.client.render;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.elifian.journal.common.WanderersJournal;
//#if MC >= 26.2
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import net.minecraft.client.renderer.BindGroupLayouts;
//#else
//$$ import com.mojang.blaze3d.platform.DestFactor;
//$$ import com.mojang.blaze3d.platform.SourceFactor;
//$$ import com.mojang.blaze3d.vertex.VertexFormat;
//#endif
//#if MC >= 26.4
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiPipeline;
//#else
//$$ import net.minecraft.client.renderer.RenderPipelines;
//#endif

public final class JournalPipelines {

//#if MC >= 26.2
    private static final RenderPipeline.Snippet MATRICES = RenderPipeline.builder().withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).buildSnippet();

    private static final BindGroupLayout TILES = BindGroupLayout.builder().withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER).withUniform("Sampler1", UniformType.COMBINED_IMAGE_SAMPLER).withUniform("Sampler2", UniformType.COMBINED_IMAGE_SAMPLER).withUniform("TileClearings", UniformType.UNIFORM_BUFFER).withUniform("TileSheet", UniformType.UNIFORM_BUFFER).build();

    private static final BindGroupLayout INK = BindGroupLayout.builder().withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER).withUniform("BestiaryInk", UniformType.UNIFORM_BUFFER).build();

    public static final RenderPipeline TARGET_BLIT = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/target_blit"))
            .withVertexShader(WanderersJournal.id("gpu/target_blit"))
            .withFragmentShader(WanderersJournal.id("gpu/target_blit"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    public static final RenderPipeline TARGET_BLIT_PREMULTIPLIED = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/target_blit_premultiplied"))
            .withVertexShader(WanderersJournal.id("gpu/target_blit"))
            .withFragmentShader(WanderersJournal.id("gpu/target_blit"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    public static final RenderPipeline PAGE = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/page"))
            .withVertexShader(WanderersJournal.id("gpu/target_blit"))
            .withFragmentShader(WanderersJournal.id("gpu/target_blit"))
            .withShaderDefine("OPAQUE")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withCull(false)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    public static final RenderPipeline PIXEL_ART = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/pixel_art"))
            .withVertexShader(WanderersJournal.id("gpu/pixel_art"))
            .withFragmentShader(WanderersJournal.id("gpu/pixel_art"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    public static final RenderPipeline MAP_TILES = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/map_tiles"))
            .withVertexShader(WanderersJournal.id("gpu/map_tiles"))
            .withFragmentShader(WanderersJournal.id("gpu/map_tiles"))
            .withBindGroupLayout(TILES)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    public static final RenderPipeline FADE = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/fade"))
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.ZERO, BlendFactor.ONE_MINUS_SRC_ALPHA)))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    public static final RenderPipeline BESTIARY_INK = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/bestiary_ink"))
            .withVertexShader(WanderersJournal.id("gpu/bestiary_ink"))
            .withFragmentShader(WanderersJournal.id("gpu/bestiary_ink"))
            .withBindGroupLayout(INK)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    public static final RenderPipeline TEXT = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/text"))
            .withVertexShader(WanderersJournal.id("gpu/journal_text"))
            .withFragmentShader(WanderersJournal.id("gpu/journal_text"))
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    public static final RenderPipeline TEXT_INTENSITY = RenderPipeline.builder(MATRICES)
            .withLocation(WanderersJournal.id("pipeline/text_intensity"))
            .withVertexShader(WanderersJournal.id("gpu/journal_text"))
            .withFragmentShader(WanderersJournal.id("gpu/journal_text"))
            .withShaderDefine("INTENSITY")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();
//#else
    //$$ private static final RenderPipeline.Snippet MATRICES = RenderPipeline.builder().withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER).withUniform("Projection", UniformType.UNIFORM_BUFFER).buildSnippet();
//$$
    //$$ public static final RenderPipeline TARGET_BLIT = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/target_blit"))
            //$$ .withVertexShader(WanderersJournal.id("gpu/target_blit"))
            //$$ .withFragmentShader(WanderersJournal.id("gpu/target_blit"))
            //$$ .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            //$$ .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            //$$ .build();
//$$
    //$$ public static final RenderPipeline TARGET_BLIT_PREMULTIPLIED = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/target_blit_premultiplied"))
            //$$ .withVertexShader(WanderersJournal.id("gpu/target_blit"))
            //$$ .withFragmentShader(WanderersJournal.id("gpu/target_blit"))
            //$$ .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
            //$$ .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            //$$ .build();
//$$
    //$$ public static final RenderPipeline PAGE = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/page"))
            //$$ .withVertexShader(WanderersJournal.id("gpu/target_blit"))
            //$$ .withFragmentShader(WanderersJournal.id("gpu/target_blit"))
            //$$ .withShaderDefine("OPAQUE")
            //$$ .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withColorTargetState(ColorTargetState.DEFAULT)
            //$$ .withCull(false)
            //$$ .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            //$$ .build();
//$$
    //$$ public static final RenderPipeline PIXEL_ART = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/pixel_art"))
            //$$ .withVertexShader(WanderersJournal.id("gpu/pixel_art"))
            //$$ .withFragmentShader(WanderersJournal.id("gpu/pixel_art"))
            //$$ .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            //$$ .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
            //$$ .build();
//$$
    //$$ public static final RenderPipeline MAP_TILES = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/map_tiles"))
            //$$ .withVertexShader(WanderersJournal.id("gpu/map_tiles"))
            //$$ .withFragmentShader(WanderersJournal.id("gpu/map_tiles"))
            //$$ .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withUniform("Sampler1", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withUniform("Sampler2", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withUniform("TileClearings", UniformType.UNIFORM_BUFFER)
            //$$ .withUniform("TileSheet", UniformType.UNIFORM_BUFFER)
            //$$ .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            //$$ .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
            //$$ .build();
//$$
    //$$ public static final RenderPipeline FADE = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/fade"))
            //$$ .withVertexShader("core/position_color")
            //$$ .withFragmentShader("core/position_color")
            //$$ .withColorTargetState(new ColorTargetState(new BlendFunction(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_ALPHA)))
            //$$ .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            //$$ .build();
//$$
    //$$ public static final RenderPipeline BESTIARY_INK = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/bestiary_ink"))
            //$$ .withVertexShader(WanderersJournal.id("gpu/bestiary_ink"))
            //$$ .withFragmentShader(WanderersJournal.id("gpu/bestiary_ink"))
            //$$ .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withUniform("BestiaryInk", UniformType.UNIFORM_BUFFER)
            //$$ .withColorTargetState(ColorTargetState.DEFAULT)
            //$$ .withVertexFormat(DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
            //$$ .build();
//$$
    //$$ public static final RenderPipeline TEXT = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/text"))
            //$$ .withVertexShader(WanderersJournal.id("gpu/journal_text"))
            //$$ .withFragmentShader(WanderersJournal.id("gpu/journal_text"))
            //$$ .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withUniform("Sampler2", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            //$$ .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS)
            //$$ .build();
//$$
    //$$ public static final RenderPipeline TEXT_INTENSITY = RenderPipeline.builder(MATRICES)
            //$$ .withLocation(WanderersJournal.id("pipeline/text_intensity"))
            //$$ .withVertexShader(WanderersJournal.id("gpu/journal_text"))
            //$$ .withFragmentShader(WanderersJournal.id("gpu/journal_text"))
            //$$ .withShaderDefine("INTENSITY")
            //$$ .withUniform("Sampler0", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withUniform("Sampler2", UniformType.COMBINED_IMAGE_SAMPLER)
            //$$ .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            //$$ .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, VertexFormat.Mode.QUADS)
            //$$ .build();
//#endif
//#if MC >= 26.4
    public static final RenderPipeline GUI = GuiPipeline.DEFAULT.pipeline();

    private static final Map<RenderPipeline, GuiPipeline> GUI_PIPELINES = new IdentityHashMap<>();
//#else
    //$$ public static final RenderPipeline GUI = RenderPipelines.GUI;
//#endif

    private JournalPipelines() {
    }

    public static GpuSampler nearest() {
        return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    }

    public static GpuSampler linear() {
        return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
    }

//#if MC >= 26.4
    public static GuiPipeline gui(RenderPipeline pipeline) {
        return GUI_PIPELINES.computeIfAbsent(pipeline, key -> key == GUI ? GuiPipeline.DEFAULT : GuiPipeline.of(() -> key));
    }

    public static GuiPipeline text(GuiPipeline vanilla) {
        if (vanilla == GuiPipeline.TEXT) return gui(TEXT);
        if (vanilla == GuiPipeline.TEXT_GRAYSCALE) return gui(TEXT_INTENSITY);
        return vanilla;
    }
//#elseif MC >= 26.2
    //$$ public static RenderPipeline text(RenderPipeline vanilla) {
        //$$ if (vanilla == RenderPipelines.GUI_TEXT) return TEXT;
        //$$ if (vanilla == RenderPipelines.GUI_TEXT_GRAYSCALE) return TEXT_INTENSITY;
        //$$ return vanilla;
    //$$ }
//#else
    //$$ public static RenderPipeline text(RenderPipeline vanilla) {
        //$$ if (vanilla == RenderPipelines.GUI_TEXT) return TEXT;
        //$$ if (vanilla == RenderPipelines.GUI_TEXT_INTENSITY) return TEXT_INTENSITY;
        //$$ return vanilla;
    //$$ }
//#endif
}
