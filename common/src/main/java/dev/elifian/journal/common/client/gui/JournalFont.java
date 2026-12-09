package dev.elifian.journal.common.client.gui;

import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
//#if MC >= 26.1
//$$ import com.mojang.blaze3d.font.GlyphInfo;
//$$ import com.mojang.blaze3d.textures.GpuTextureView;
//$$ import com.mojang.blaze3d.vertex.VertexConsumer;
//$$ import dev.elifian.journal.common.client.render.JournalPipelines;
//$$ import dev.elifian.journal.common.mixin.client.FontAccessor;
//$$ import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
//$$ import java.util.WeakHashMap;
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.client.gui.GlyphSource;
//$$ import net.minecraft.client.gui.font.TextRenderable;
//$$ import net.minecraft.client.gui.font.glyphs.BakedGlyph;
//$$ import net.minecraft.client.gui.font.glyphs.EffectGlyph;
//$$ import net.minecraft.client.renderer.rendertype.RenderType;
//$$ import net.minecraft.network.chat.FontDescription;
//$$ import net.minecraft.network.chat.Style;
//$$ import net.minecraft.util.RandomSource;
//$$ import org.jetbrains.annotations.Nullable;
//$$ import org.joml.Matrix4fc;
//#else
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.IdentityHashMap;
import java.util.function.Supplier;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
//#endif
//#if MC >= 26.4
//$$ import net.minecraft.client.gui.GuiPipeline;
//#elseif MC >= 26.1
//$$ import com.mojang.blaze3d.pipeline.RenderPipeline;
//#endif

/**
 * Draws its glyphs through the journal's copies of the vanilla text shaders: GUI resource packs rewrite
 * {@code rendertype_text} to move vanilla text, and the journal's text must stay where its layout put it.
 */
//#if MC >= 26.1
//$$ public final class JournalFont extends Font {
//$$
    //$$ JournalFont(Function<ResourceLocation, GlyphSource> fonts) {
        //$$ super(new Glyphs(fonts));
    //$$ }
//$$
    //$$ private static Font.Provider vanilla() {
        //$$ return ((FontAccessor) Minecraft.getInstance().font).wanderersJournal$provider();
    //$$ }
//$$
    //$$ private static TextRenderable createEffect(float x0, float y0, float x1, float y1, float depth, int color, int shadowColor, float shadowOffset) {
        //$$ return new Renderable<>(vanilla().effect().createEffect(x0, y0, x1, y1, depth, color, shadowColor, shadowOffset));
    //$$ }
//$$
    //$$ private static final class Glyphs implements Font.Provider {
//$$
        //$$ private final Map<GlyphSource, Source> sources = new WeakHashMap<>();
        //$$ private final Function<ResourceLocation, GlyphSource> fonts;
//$$
        //$$ Glyphs(Function<ResourceLocation, GlyphSource> fonts) {
            //$$ this.fonts = fonts;
        //$$ }
//$$
        //$$ @Override
        //$$ public GlyphSource glyphs(FontDescription description) {
            //$$ GlyphSource vanilla = description instanceof FontDescription.Resource resource ? fonts.apply(resource.id()) : vanilla().glyphs(description);
            //$$ return sources.computeIfAbsent(vanilla, Source::new);
        //$$ }
//$$
        //$$ @Override
        //$$ public EffectGlyph effect() {
            //$$ return JournalFont::createEffect;
        //$$ }
    //$$ }
//$$
    //$$ private static final class Source implements GlyphSource {
//$$
        //$$ private final Int2ObjectOpenHashMap<BakedGlyph> glyphs = new Int2ObjectOpenHashMap<>();
        //$$ private final GlyphSource vanilla;
//$$
        //$$ Source(GlyphSource vanilla) {
            //$$ this.vanilla = vanilla;
        //$$ }
//$$
        //$$ @Override
        //$$ public BakedGlyph getGlyph(int codepoint) {
            //$$ return glyphs.computeIfAbsent(codepoint, (int key) -> new Glyph(vanilla.getGlyph(key)));
        //$$ }
//$$
        //$$ @Override
        //$$ public BakedGlyph getRandomGlyph(RandomSource random, int width) {
            //$$ return new Glyph(vanilla.getRandomGlyph(random, width));
        //$$ }
    //$$ }
//$$
    //$$ private record Glyph(BakedGlyph vanilla) implements BakedGlyph {
//$$
        //$$ @Override
        //$$ public GlyphInfo info() {
            //$$ return vanilla.info();
        //$$ }
//$$
        //$$ @Override
        //$$ public TextRenderable.@Nullable Styled createGlyph(float x, float y, int color, int shadowColor, Style style, float boldOffset, float shadowOffset) {
            //$$ TextRenderable.Styled glyph = vanilla.createGlyph(x, y, color, shadowColor, style, boldOffset, shadowOffset);
            //$$ return glyph == null ? null : new StyledRenderable(glyph);
        //$$ }
    //$$ }
//$$
    //$$ private static class Renderable<T extends TextRenderable> implements TextRenderable {
//$$
        //$$ final T vanilla;
//$$
        //$$ Renderable(T vanilla) {
            //$$ this.vanilla = vanilla;
        //$$ }
//$$
        //$$ @Override
        //$$ public void render(Matrix4fc pose, VertexConsumer buffer, int packedLightCoords, boolean flat) {
            //$$ vanilla.render(pose, buffer, packedLightCoords, flat);
        //$$ }
//$$
        //$$ @Override
        //$$ public RenderType renderType(Font.DisplayMode displayMode) {
            //$$ return vanilla.renderType(displayMode);
        //$$ }
//$$
        //$$ @Override
        //$$ public GpuTextureView textureView() {
            //$$ return vanilla.textureView();
        //$$ }
//$$
        //$$ @Override
//#if MC >= 26.4
        //$$ public GuiPipeline guiPipeline() {
//#else
        //$$ public RenderPipeline guiPipeline() {
//#endif
            //$$ return JournalPipelines.text(vanilla.guiPipeline());
        //$$ }
//$$
        //$$ @Override
        //$$ public float left() {
            //$$ return vanilla.left();
        //$$ }
//$$
        //$$ @Override
        //$$ public float top() {
            //$$ return vanilla.top();
        //$$ }
//$$
        //$$ @Override
        //$$ public float right() {
            //$$ return vanilla.right();
        //$$ }
//$$
        //$$ @Override
        //$$ public float bottom() {
            //$$ return vanilla.bottom();
        //$$ }
    //$$ }
//$$
    //$$ private static final class StyledRenderable extends Renderable<TextRenderable.Styled> implements TextRenderable.Styled {
//$$
        //$$ StyledRenderable(TextRenderable.Styled vanilla) {
            //$$ super(vanilla);
        //$$ }
//$$
        //$$ @Override
        //$$ public Style style() {
            //$$ return vanilla.style();
        //$$ }
//$$
        //$$ @Override
        //$$ public float activeLeft() {
            //$$ return vanilla.activeLeft();
        //$$ }
//$$
        //$$ @Override
        //$$ public float activeTop() {
            //$$ return vanilla.activeTop();
        //$$ }
//$$
        //$$ @Override
        //$$ public float activeRight() {
            //$$ return vanilla.activeRight();
        //$$ }
//$$
        //$$ @Override
        //$$ public float activeBottom() {
            //$$ return vanilla.activeBottom();
        //$$ }
    //$$ }
//$$ }
//#else
public final class JournalFont extends Font {

    /** Render thread only; glyph render types are memoised per font texture, so the map stays small. */
    private static final Map<RenderType, RenderType> JOURNAL_TYPES = new IdentityHashMap<>();
    private static ShaderInstance textShader;
    private static ShaderInstance intensityShader;
    private static final Supplier<ShaderInstance> JOURNAL_TEXT = () -> textShader;
    private static final Supplier<ShaderInstance> JOURNAL_INTENSITY = () -> intensityShader;

    private MultiBufferSource vanillaBuffers;
    private MultiBufferSource journalBuffers;

    JournalFont(Function<ResourceLocation, FontSet> fonts) {
        super(fonts, false);
    }

    public static void setTextShader(ShaderInstance loaded) {
        textShader = loaded;
    }

    public static void setIntensityShader(ShaderInstance loaded) {
        intensityShader = loaded;
    }

    @Override
    public int drawInBatch(String text, float x, float y, int color, boolean dropShadow, Matrix4f matrix, MultiBufferSource buffer, Font.DisplayMode displayMode, int backgroundColor, int packedLightCoords, boolean bidirectional) {
        return super.drawInBatch(text, x, y, color, dropShadow, matrix, journal(buffer), displayMode, backgroundColor, packedLightCoords, bidirectional);
    }

    @Override
    public int drawInBatch(FormattedCharSequence text, float x, float y, int color, boolean dropShadow, Matrix4f matrix, MultiBufferSource buffer, Font.DisplayMode displayMode, int backgroundColor, int packedLightCoords) {
        return super.drawInBatch(text, x, y, color, dropShadow, matrix, journal(buffer), displayMode, backgroundColor, packedLightCoords);
    }

    @Override
    public void drawInBatch8xOutline(FormattedCharSequence text, float x, float y, int color, int backgroundColor, Matrix4f matrix, MultiBufferSource bufferSource, int packedLightCoords) {
        super.drawInBatch8xOutline(text, x, y, color, backgroundColor, matrix, journal(bufferSource), packedLightCoords);
    }

    private MultiBufferSource journal(MultiBufferSource buffer) {
        if (buffer != vanillaBuffers) {
            vanillaBuffers = buffer;
            journalBuffers = type -> buffer.getBuffer(JOURNAL_TYPES.computeIfAbsent(type, JournalType::new));
        }
        return journalBuffers;
    }

    /** A vanilla render type whose text shader, once set up, is swapped for the journal's copy; other shaders pass through. */
    private static final class JournalType extends RenderType {

        JournalType(RenderType vanilla) {
            super("wanderers_journal_text", vanilla.format(), vanilla.mode(), vanilla.bufferSize(), vanilla.affectsCrumbling(), vanilla.sortOnUpload(), () -> setUp(vanilla), vanilla::clearRenderState);
        }

        private static void setUp(RenderType vanilla) {
            vanilla.setupRenderState();
            ShaderInstance shader = RenderSystem.getShader();
            if (shader == GameRenderer.getRendertypeTextShader()) RenderSystem.setShader(JOURNAL_TEXT);
            else if (shader == GameRenderer.getRendertypeTextIntensityShader()) RenderSystem.setShader(JOURNAL_INTENSITY);
        }
    }
}
//#endif
