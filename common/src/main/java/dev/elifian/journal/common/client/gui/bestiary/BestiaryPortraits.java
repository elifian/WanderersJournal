package dev.elifian.journal.common.client.gui.bestiary;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.PixelArt;
import dev.elifian.journal.common.client.gui.RenderTargets;
import dev.elifian.journal.common.client.gui.TargetQuad;
import dev.elifian.journal.common.find.FindEntry;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
//#if MC >= 26.1
//$$ import com.mojang.blaze3d.buffers.Std140Builder;
//$$ import dev.elifian.journal.common.client.render.ElementSink;
//$$ import dev.elifian.journal.common.client.render.GpuQuads;
//$$ import dev.elifian.journal.common.client.render.GuiTarget;
//$$ import dev.elifian.journal.common.client.render.JournalPipelines;
//$$ import dev.elifian.journal.common.client.render.TargetPass;
//$$ import net.minecraft.client.gui.navigation.ScreenRectangle;
//$$ import net.minecraft.client.gui.render.TextureSetup;
//$$ import net.minecraft.client.multiplayer.ClientLevel;
//$$ import net.minecraft.client.renderer.entity.state.EntityRenderState;
//$$ import net.minecraft.util.ARGB;
//$$ import net.minecraft.util.Mth;
//$$ import net.minecraft.util.ProblemReporter;
//$$ import net.minecraft.world.entity.EntitySpawnReason;
//$$ import net.minecraft.world.entity.animal.fish.WaterAnimal;
//$$ import net.minecraft.world.entity.monster.Ghast;
//$$ import net.minecraft.world.entity.monster.Phantom;
//$$ import net.minecraft.world.level.storage.TagValueInput;
//$$ import net.minecraft.world.level.storage.TagValueOutput;
//$$ import org.joml.Matrix3x2fStack;
//$$ import org.joml.Vector2f;
//#else
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.elifian.journal.common.client.gui.OffscreenPass;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.animal.WaterAnimal;
import org.joml.Matrix4f;
//#endif
//#if MC >= 26.2
//$$ import net.minecraft.world.entity.animal.bee.Bee;
//$$ import net.minecraft.world.entity.animal.parrot.Parrot;
//#else
import net.minecraft.world.entity.animal.FlyingAnimal;
//#endif

public final class BestiaryPortraits {

    private static final float YAW = 30.0f;
    private static final float PITCH = (float) Math.toRadians(12.0);
    private static final float FILL = 0.86f;
    private static final float DEPTH_FACTOR = 1.42f;
    private static final int PROBE = 128;
    private static final float PROBE_FILL = 0.25f;
    private static final float PROBE_FEET = 0.7f;
    private static final int PAINTS_PER_FRAME = 2;
    private static final int CACHE_LIMIT = 160;
    private static final float ITEM_SIZE = 16.0f;
    private static final float FULL_STROKE_SIZE = 100.0f;
    private static final float SILHOUETTE_ALPHA = 0.3f;
    private static final float SCENE_PITCH = (float) Math.toRadians(25.0);
    private static final float SCENE_YAW = (float) Math.toRadians(30.0);
    private static final Component UNSEEN = Component.translatable("journal.wanderers_journal.bestiary.unseen");
    /** Share of the card height the margin note may take before it is left out. */
    private static final float NOTE_SHARE = 0.34f;
//#if MC >= 26.1
    //$$ private static int portraitIds;
//#endif


    private final Map<Specimen, Bounds> bounds = new HashMap<>();
    /** Specimens whose model left the probe empty (invisible, never-rendering or non-living types): their cards show a stand-in dummy. */
    private final Map<Specimen, Dummy> blank = new HashMap<>();
    private final LinkedHashMap<Key, RenderTarget> portraits = new LinkedHashMap<>(16, 0.75f, true);
    private final LinkedHashMap<ItemKey, RenderTarget> items = new LinkedHashMap<>(16, 0.75f, true);
    private final LinkedHashMap<DummyKey, RenderTarget> dummies = new LinkedHashMap<>(16, 0.75f, true);
    private final LinkedHashMap<SceneKey, RenderTarget> scenes = new LinkedHashMap<>(16, 0.75f, true);
    private @Nullable RenderTarget scratch;
    private int paintBudget;

    public void beginFrame() {
        paintBudget = PAINTS_PER_FRAME;
    }

    /** {@code textScale} is the journal layout scale, so the dummy note matches the page text. */
    public void draw(GuiGraphics graphics, Area screen, float textScale, EntityType<?> type, CompoundTag look, boolean known) {
        Specimen specimen = new Specimen(type, look);
        Dummy dummy = blank.get(specimen);
        if (dummy != null) drawDummy(graphics, screen, textScale, dummy, known);
        else drawModel(graphics, screen, specimen, known);
    }

    private void drawModel(GuiGraphics graphics, Area screen, Specimen specimen, boolean known) {
        float guiScale = guiScale();
        Key key = new Key(specimen, known, pixels(screen.width(), guiScale), pixels(screen.height(), guiScale));
        RenderTarget portrait = cached(graphics, portraits, key, () -> paint(graphics, key, guiScale));
        if (portrait != null) blit(graphics, screen, portrait, known ? 1.0f : SILHOUETTE_ALPHA);
    }

    private void drawDummy(GuiGraphics graphics, Area screen, float textScale, Dummy dummy, boolean known) {
        Font font = JournalFonts.font();
        List<FormattedCharSequence> note = known ? note(font, screen, textScale) : List.of();
        float lineHeight = font.lineHeight * textScale;
        Area figure = new Area(screen.x(), screen.y(), screen.width(), screen.height() - Math.round(note.size() * lineHeight));
        float guiScale = guiScale();
        DummyKey key = new DummyKey(dummy, known, pixels(figure.width(), guiScale), pixels(figure.height(), guiScale));
        RenderTarget inked = cached(graphics, dummies, key, () -> paintDummy(graphics, key, guiScale));
        if (inked != null) blit(graphics, figure, inked, known ? 1.0f : SILHOUETTE_ALPHA);
        for (int line = 0; line < note.size(); line++) {
            graphics.pose().pushPose();
            JournalGui.translate(graphics, screen.x() + screen.width(), figure.y() + figure.height() + line * lineHeight);
            JournalGui.scale(graphics, textScale, textScale);
            graphics.drawString(font, note.get(line), -font.width(note.get(line)), 0, JournalPalette.INK_SOFT, false);
            graphics.pose().popPose();
        }
    }

    /** Empty when the wrapped note would crowd the dummy out of a small card, so grid avatars never carry text. */
    private static List<FormattedCharSequence> note(Font font, Area screen, float textScale) {
        List<FormattedCharSequence> lines = font.split(UNSEEN, Math.round(screen.width() / textScale));
        return lines.size() * font.lineHeight * textScale > screen.height() * NOTE_SHARE ? List.of() : lines;
    }

    public void drawItem(GuiGraphics graphics, Area screen, ItemStack stack) {
        float guiScale = guiScale();
        ItemKey key = new ItemKey(stack.getItem(), pixels(screen.width(), guiScale), pixels(screen.height(), guiScale));
        RenderTarget item = cached(graphics, items, key, () -> paintItem(graphics, key, stack));
        if (item != null) blit(graphics, screen, item, 1.0f);
    }

    public void drawScene(GuiGraphics graphics, Area screen, List<FindEntry.Placed> picture, boolean known) {
        if (picture.isEmpty()) return;
        float guiScale = guiScale();
        SceneKey key = new SceneKey(picture, known, pixels(screen.width(), guiScale), pixels(screen.height(), guiScale));
        RenderTarget scene = cached(graphics, scenes, key, () -> paintScene(graphics, key, guiScale));
        if (scene != null) blit(graphics, screen, scene, known ? 1.0f : SILHOUETTE_ALPHA);
    }

    private <K extends Extent> @Nullable RenderTarget cached(GuiGraphics graphics, LinkedHashMap<K, RenderTarget> cache, K key, Supplier<RenderTarget> paint) {
        RenderTarget existing = cache.get(key);
        if (existing != null) return existing;
        if (paintBudget == 0 || key.width() <= 0 || key.height() <= 0) return null;
        paintBudget--;
        RenderTarget painted = painted(graphics, paint);
        if (painted != null) store(cache, key, painted);
        return painted;
    }

    private static float guiScale() {
        return (float) Minecraft.getInstance().getWindow().getGuiScale();
    }

    private static int pixels(int size, float guiScale) {
        return Math.round(size * guiScale);
    }

    private static float stroke(float guiScale, int height) {
        return Math.max(1.0f, Math.round(guiScale * Math.min(1.0f, height / FULL_STROKE_SIZE)));
    }

    private RenderTarget inked(int width, int height, float stroke, int paper) {
//#if MC >= 26.1
        //$$ RenderTarget inked = RenderTargets.sized(null, width, height, false);
//#else
        RenderTarget inked = RenderTargets.sized(null, width, height, false, GlConst.GL_NEAREST);
//#endif
        ink(scratch, inked, stroke, paper);
        return inked;
    }

    private @Nullable RenderTarget paint(GuiGraphics graphics, Key key, float guiScale) {
        Specimen specimen = key.specimen();
        LivingEntity living = creature(specimen);
        Bounds extent = living == null ? null : bounds.computeIfAbsent(specimen, unused -> measure(graphics, living));
        if (extent == null) {
            blank.put(specimen, Dummy.of(specimen.type(), living));
            WanderersJournal.LOGGER.warn("Bestiary portrait of {} drew nothing, showing a stand-in dummy", BuiltInRegistries.ENTITY_TYPE.getKey(specimen.type()));
            return null;
        }
        float scale = Math.min(key.width() / extent.width(), key.height() / extent.height()) * FILL;
        scratch = fit(scratch, key.width(), key.height());
        capture(graphics, scratch, scratch.width, scratch.height, canvas -> pose(canvas, key.width() / 2.0f - extent.centerX() * scale, key.height() / 2.0f - extent.centerY() * scale, scale, living));
        return inked(key.width(), key.height(), stroke(guiScale, key.height()), key.known() ? JournalPalette.PAPER : JournalPalette.INK);
    }

    /** Paints the dummy where a captured model would be, so the same ink pass gives it the studied shading or the unexplored silhouette. */
    private RenderTarget paintDummy(GuiGraphics graphics, DummyKey key, float guiScale) {
        Dummy dummy = key.dummy();
        float scale = Math.min(key.width() / (float) dummy.width, key.height() / (float) dummy.height) * FILL;
        float width = dummy.width * scale;
        float height = dummy.height * scale;
        scratch = fit(scratch, key.width(), key.height());
        capture(graphics, scratch, key.width(), key.height(), canvas -> PixelArt.blit(canvas, dummy.texture, (key.width() - width) / 2.0f, (key.height() - height) / 2.0f, width, height, 0.0f, 0.0f, dummy.width, dummy.height, dummy.width, dummy.height));
        return inked(key.width(), key.height(), stroke(guiScale, key.height()), key.known() ? JournalPalette.PAPER : JournalPalette.INK);
    }

    private RenderTarget paintItem(GuiGraphics graphics, ItemKey key, ItemStack stack) {
        scratch = fit(scratch, key.width(), key.height());
        capture(graphics, scratch, ITEM_SIZE, ITEM_SIZE, canvas -> canvas.renderFakeItem(stack, 0, 0));
        return inked(key.width(), key.height(), 0.0f, JournalPalette.PAPER);
    }

    private RenderTarget paintScene(GuiGraphics graphics, SceneKey key, float guiScale) {
        Quaternionf rotation = new Quaternionf().rotateX(SCENE_PITCH).rotateY(SCENE_YAW);
        Vector3f min = new Vector3f(Float.MAX_VALUE);
        Vector3f max = new Vector3f(-Float.MAX_VALUE);
        for (FindEntry.Placed placed : key.picture()) {
            min.min(new Vector3f(placed.pos().getX(), placed.pos().getY(), placed.pos().getZ()));
            max.max(new Vector3f(placed.pos().getX() + 1, placed.pos().getY() + 1, placed.pos().getZ() + 1));
        }
        Vector3f center = new Vector3f(min).add(max).mul(0.5f);
        float left = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float bottom = Float.MAX_VALUE;
        float top = -Float.MAX_VALUE;
        for (int corner = 0; corner < 8; corner++) {
            Vector3f projected = rotation.transform(new Vector3f((corner & 1) == 0 ? min.x : max.x, (corner & 2) == 0 ? min.y : max.y, (corner & 4) == 0 ? min.z : max.z).sub(center));
            left = Math.min(left, projected.x);
            right = Math.max(right, projected.x);
            bottom = Math.min(bottom, projected.y);
            top = Math.max(top, projected.y);
        }
        float scale = Math.min(key.width() / (right - left), key.height() / (top - bottom)) * FILL;
        float x = key.width() / 2.0f - (left + right) / 2.0f * scale;
        float y = key.height() / 2.0f + (bottom + top) / 2.0f * scale;
        scratch = fit(scratch, key.width(), key.height());
        capture(graphics, scratch, scratch.width, scratch.height, canvas -> renderScene(canvas, key.picture(), rotation, center, x, y, scale));
        return inked(key.width(), key.height(), stroke(guiScale, key.height()), key.known() ? JournalPalette.PAPER : JournalPalette.INK);
    }

    /** Null when the model left no pixel in the probe. */
    private @Nullable Bounds measure(GuiGraphics graphics, LivingEntity living) {
        scratch = fit(scratch, PROBE, PROBE);
        float probe = PROBE * PROBE_FILL / Math.max(living.getBbWidth() * DEPTH_FACTOR, living.getBbHeight());
        float pivotX = PROBE / 2.0f;
        float pivotY = PROBE * PROBE_FEET;
        capture(graphics, scratch, PROBE, PROBE, canvas -> pose(canvas, pivotX, pivotY, probe, living));
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = -1;
        int maxY = -1;
        try (NativeImage image = probe(scratch)) {
            for (int row = 0; row < PROBE; row++) {
                for (int column = 0; column < PROBE; column++) {
                    if (image.getPixelRGBA(column, PROBE - 1 - row) >>> 24 == 0) continue;
                    int top = PROBE - 1 - row;
                    minX = Math.min(minX, column);
                    maxX = Math.max(maxX, column);
                    minY = Math.min(minY, top);
                    maxY = Math.max(maxY, top);
                }
            }
        }
        if (maxX < 0) return null;
        return new Bounds((maxX - minX + 1) / probe, (maxY - minY + 1) / probe, ((minX + maxX + 1) / 2.0f - pivotX) / probe, ((minY + maxY + 1) / 2.0f - pivotY) / probe);
    }

    private static <K> void store(LinkedHashMap<K, RenderTarget> cache, K key, RenderTarget target) {
        cache.put(key, target);
        if (cache.size() <= CACHE_LIMIT) return;
        Iterator<RenderTarget> eldest = cache.values().iterator();
        eldest.next().destroyBuffers();
        eldest.remove();
    }

    private static float red(int color) {
        return (color >> 16 & 0xFF) / 255.0f;
    }

    private static float green(int color) {
        return (color >> 8 & 0xFF) / 255.0f;
    }

    private static float blue(int color) {
        return (color & 0xFF) / 255.0f;
    }

    private interface Extent {

        int width();

        int height();
    }

    private record Specimen(EntityType<?> type, CompoundTag look) {
    }

    private record Key(Specimen specimen, boolean known, int width, int height) implements Extent {
    }

    private record ItemKey(Item item, int width, int height) implements Extent {
    }

    private record SceneKey(List<FindEntry.Placed> picture, boolean known, int width, int height) implements Extent {
    }

    private record DummyKey(Dummy dummy, boolean known, int width, int height) implements Extent {
    }

    private record Bounds(float width, float height, float centerX, float centerY) {
    }

    /** Blocky stand-in for a creature the probe could not draw, picked from its type so a fish card does not show a biped; it carries a "?" on its body. */
    private enum Dummy {
        BIPED(48, 100),
        QUADRUPED(73, 66),
        FLYER(90, 67),
        SWIMMER(61, 38);

        private static final Set<MobCategory> WATER = EnumSet.of(MobCategory.WATER_CREATURE, MobCategory.WATER_AMBIENT, MobCategory.UNDERGROUND_WATER_CREATURE);
        /** Hitbox height to width ratio above which a creature stands upright; a cow is 1.55, a creeper 2.8. */
        private static final float UPRIGHT = 1.8f;

        private final ResourceLocation texture = WanderersJournal.id("textures/gui/journal/bestiary/dummy_" + name().toLowerCase(Locale.ROOT) + ".png");
        private final int width;
        private final int height;

        Dummy(int width, int height) {
            this.width = width;
            this.height = height;
        }

        private static Dummy of(EntityType<?> type, @Nullable LivingEntity living) {
            if (living instanceof WaterAnimal || WATER.contains(type.getCategory())) return SWIMMER;
//#if MC >= 26.2
            //$$ if (living instanceof Ghast || living instanceof Phantom || living instanceof Bee || living instanceof Parrot) return FLYER;
//#elseif MC >= 26.1
            //$$ if (living instanceof Ghast || living instanceof Phantom || living instanceof FlyingAnimal) return FLYER;
//#else
            if (living instanceof FlyingMob || living instanceof FlyingAnimal) return FLYER;
//#endif
            return type.getHeight() > type.getWidth() * UPRIGHT ? BIPED : QUADRUPED;
        }
    }

//#if MC >= 26.1
    //$$ private static @Nullable RenderTarget painted(GuiGraphics graphics, Supplier<RenderTarget> paint) {
        //$$ return paint.get();
    //$$ }
//$$
    //$$ private static NativeImage probe(RenderTarget target) {
        //$$ return TargetPass.read(target, 0, 0, PROBE, PROBE);
    //$$ }
//$$
    //$$ private static @Nullable LivingEntity creature(Specimen specimen) {
        //$$ ClientLevel level = Minecraft.getInstance().level;
        //$$ LivingEntity living = specimen.type().create(level, EntitySpawnReason.LOAD) instanceof LivingEntity created ? created : null;
        //$$ if (living == null) return null;
        //$$ living.setId(--portraitIds);
        //$$ if (specimen.look().isEmpty()) return living;
        //$$ TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        //$$ living.saveWithoutId(saved);
        //$$ living.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult().merge(specimen.look())));
        //$$ return living;
    //$$ }
//$$
    //$$ private static void renderScene(GuiGraphics graphics, List<FindEntry.Placed> picture, Quaternionf rotation, Vector3f center, float x, float y, float scale) {
        //$$ Minecraft minecraft = Minecraft.getInstance();
        //$$ RenderTarget target = GuiTarget.target(minecraft.getMainRenderTarget());
        //$$ int guiScale = minecraft.getWindow().getGuiScale();
        //$$ int width = Mth.positiveCeilDiv(target.width, guiScale);
        //$$ int height = Mth.positiveCeilDiv(target.height, guiScale);
        //$$ PoseStack pose = graphics.pose();
        //$$ Vector2f origin = pose.transformPosition(x, y, new Vector2f());
        //$$ ScreenRectangle bounds = new ScreenRectangle(0, 0, width, height);
        //$$ ((ElementSink) graphics).wanderersJournal$submitPicture(new BlockSceneRenderer.State(List.copyOf(picture), rotation, center, origin.x - width / 2.0f, origin.y - height / 2.0f, scale * pose.m00(), 0, 0, width, height, null, bounds));
    //$$ }
//$$
    //$$ private static void capture(GuiGraphics graphics, RenderTarget target, float width, float height, Consumer<GuiGraphics> draw) {
        //$$ TargetPass.clear(target);
        //$$ GuiTarget.draw(target, 0.0f, 0.0f, width, height, draw);
    //$$ }
//$$
    //$$ private static void pose(GuiGraphics graphics, float x, float y, float scale, LivingEntity living) {
        //$$ living.yBodyRot = 180.0f + YAW;
        //$$ living.setYRot(180.0f + YAW);
        //$$ living.yHeadRot = living.getYRot();
        //$$ living.yHeadRotO = living.getYRot();
        //$$ living.setXRot(0.0f);
        //$$ Minecraft minecraft = Minecraft.getInstance();
        //$$ EntityRenderState state = minecraft.getEntityRenderDispatcher().getRenderer(living).createRenderState(living, 1.0f);
        //$$ state.shadowPieces.clear();
        //$$ state.outlineColor = 0;
        //$$ Quaternionf camera = new Quaternionf().rotateX(PITCH);
        //$$ Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(camera);
        //$$ RenderTarget target = GuiTarget.target(minecraft.getMainRenderTarget());
        //$$ int guiScale = minecraft.getWindow().getGuiScale();
        //$$ int width = Mth.positiveCeilDiv(target.width, guiScale);
        //$$ int height = Mth.positiveCeilDiv(target.height, guiScale);
        //$$ PoseStack pose = graphics.pose();
        //$$ Vector2f origin = pose.transformPosition(x, y, new Vector2f());
        //$$ float size = scale * pose.m00();
        //$$ graphics.entity(state, size, new Vector3f((origin.x - width / 2.0f) / size, (origin.y - height / 2.0f) / size, 0.0f), rotation, camera, 0, 0, width, height);
    //$$ }
//$$
    //$$ private static void ink(RenderTarget source, RenderTarget portrait, float stroke, int paper) {
        //$$ TargetPass.clear(portrait);
        //$$ GpuQuads quad = TargetQuad.quad(new GpuQuads(JournalPipelines.BESTIARY_INK, TextureSetup.singleTexture(source.getColorTextureView(), JournalPipelines.nearest())), 0.0f, 0.0f, 1.0f, 1.0f, -1);
        //$$ new TargetPass(portrait, 0.0f, 1.0f, 1.0f, 0.0f).draw(quad, TargetPass.uniform("BestiaryInk", 32, builder -> putInk(builder, stroke, paper)));
    //$$ }
//$$
    //$$ private static void putInk(Std140Builder builder, float stroke, int paper) {
        //$$ builder.putVec3(red(JournalPalette.INK), green(JournalPalette.INK), blue(JournalPalette.INK));
        //$$ builder.putVec3(red(paper), green(paper), blue(paper));
        //$$ builder.putFloat(stroke);
    //$$ }
//$$
    //$$ private static void blit(GuiGraphics graphics, Area screen, RenderTarget portrait, float alpha) {
        //$$ TargetQuad.blit(graphics, JournalPipelines.TARGET_BLIT, portrait, JournalPipelines.nearest(), screen.x(), screen.y(), screen.width(), screen.height(), ARGB.white(alpha));
    //$$ }
//$$
    //$$ private static RenderTarget fit(@Nullable RenderTarget target, int width, int height) {
        //$$ return RenderTargets.sized(target, width, height, true);
    //$$ }
//#else
    private static ShaderInstance shader;

    private static @Nullable RenderTarget painted(GuiGraphics graphics, Supplier<RenderTarget> paint) {
        graphics.flush();
        OffscreenPass pass = new OffscreenPass();
        RenderTarget painted = paint.get();
        pass.end();
        return painted;
    }

    private static NativeImage probe(RenderTarget target) {
        NativeImage image = new NativeImage(PROBE, PROBE, false);
        RenderSystem.bindTexture(target.getColorTextureId());
        image.downloadTexture(0, false);
        image.flipY();
        return image;
    }

    private static @Nullable LivingEntity creature(Specimen specimen) {
        LivingEntity living = specimen.type().create(Minecraft.getInstance().level) instanceof LivingEntity created ? created : null;
        if (living != null && !specimen.look().isEmpty()) living.load(living.saveWithoutId(new CompoundTag()).merge(specimen.look()));
        return living;
    }

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
    }

    private static void renderScene(GuiGraphics graphics, List<FindEntry.Placed> picture, Quaternionf rotation, Vector3f center, float x, float y, float scale) {
        PoseStack pose = graphics.pose();
        pose.translate(x, y, 0.0f);
        pose.scale(scale, -scale, scale);
        pose.mulPose(rotation);
        pose.translate(-center.x, -center.y, -center.z);
        Lighting.setupFor3DItems();
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        for (FindEntry.Placed placed : picture) {
            pose.pushPose();
            pose.translate(placed.pos().getX(), placed.pos().getY(), placed.pos().getZ());
            blocks.renderSingleBlock(placed.state(), pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private static void capture(GuiGraphics graphics, RenderTarget target, float width, float height, Consumer<GuiGraphics> draw) {
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        OffscreenPass.project(0.0f, width, height, 0.0f);
        graphics.pose().pushPose();
        graphics.pose().setIdentity();
        draw.accept(graphics);
        graphics.flush();
        graphics.pose().popPose();
    }

    private static void pose(GuiGraphics graphics, float x, float y, float scale, LivingEntity living) {
        living.yBodyRot = 180.0f + YAW;
        living.setYRot(180.0f + YAW);
        living.yHeadRot = living.getYRot();
        living.yHeadRotO = living.getYRot();
        living.setXRot(0.0f);
        Quaternionf camera = new Quaternionf().rotateX(PITCH);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(camera);
        InventoryScreen.renderEntityInInventory(graphics, x, y, scale, new Vector3f(), rotation, camera, living);
    }

    private static void ink(RenderTarget source, RenderTarget portrait, float stroke, int paper) {
        portrait.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        portrait.clear(Minecraft.ON_OSX);
        shader.safeGetUniform("Ink").set(red(JournalPalette.INK), green(JournalPalette.INK), blue(JournalPalette.INK));
        shader.safeGetUniform("Paper").set(red(paper), green(paper), blue(paper));
        portrait.bindWrite(true);
        shader.safeGetUniform("Stroke").set(stroke);
        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, source.getColorTextureId());
        OffscreenPass.project(0.0f, 1.0f, 1.0f, 0.0f);
        TargetQuad.draw(new Matrix4f(), 0.0f, 0.0f, 1.0f, 1.0f);
        RenderSystem.enableDepthTest();
    }

    private static void blit(GuiGraphics graphics, Area screen, RenderTarget portrait, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);
        TargetQuad.blit(graphics.pose().last().pose(), portrait, screen.x(), screen.y(), screen.width(), screen.height());
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static RenderTarget fit(@Nullable RenderTarget target, int width, int height) {
        RenderTarget fitted = RenderTargets.sized(target, width, height, true, GlConst.GL_NEAREST);
        fitted.setClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        return fitted;
    }
//#endif
}
