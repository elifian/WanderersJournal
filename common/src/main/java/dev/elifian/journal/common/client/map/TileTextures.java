package dev.elifian.journal.common.client.map;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.TileRef;
import dev.elifian.journal.common.api.TileTextureSpec;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.profiling.ProfilerFiller;
//#if MC >= 26.1
//$$ import com.mojang.blaze3d.buffers.Std140Builder;
//$$ import com.mojang.blaze3d.pipeline.RenderTarget;
//$$ import dev.elifian.journal.common.client.render.TargetPass;
//$$ import net.minecraft.resources.FileToIdConverter;
//#else
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
//#endif

//#if MC >= 26.1
//$$ public final class TileTextures extends SimpleJsonResourceReloadListener<JsonElement> {
//#else
public final class TileTextures extends SimpleJsonResourceReloadListener {
//#endif

    public static final ResourceLocation UNKNOWN = WanderersJournal.id("unknown");
    private static final Codec<TileTextureSpec.Texture> TEXTURE = RecordCodecBuilder.create(instance -> instance.group(ResourceLocation.CODEC.fieldOf("texture").forGetter(TileTextureSpec.Texture::texture), ExtraCodecs.POSITIVE_INT.optionalFieldOf("weight", 1).forGetter(TileTextureSpec.Texture::weight)).apply(instance, TileTextureSpec.Texture::new));
    private static final Codec<TileTextureSpec.Stitch> STITCH = StringRepresentable.fromEnum(TileTextureSpec.Stitch::values);
    static final Codec<TileTextureSpec> DEFINITION = RecordCodecBuilder.create(instance -> instance.group(ExtraCodecs.nonEmptyList(TEXTURE.listOf()).fieldOf("textures").forGetter(TileTextureSpec::textures), ResourceLocation.CODEC.listOf().optionalFieldOf("groups", List.of()).forGetter(TileTextureSpec::groups), Codec.unboundedMap(TileRef.CODEC, STITCH).optionalFieldOf("stitch", Map.of()).forGetter(TileTextureSpec::stitch), TileRef.CODEC.fieldOf("water").codec().optionalFieldOf("shore").forGetter(TileTextureSpec::shoreWater), TileRef.CODEC.listOf().optionalFieldOf("flows_into", List.of()).forGetter(TileTextureSpec::flowsInto)).apply(instance, TileTextureSpec::new));

//#if MC < 26.1
    private static final Gson GSON = new GsonBuilder().create();
//#endif
    static final int MAX_CLEARINGS = 64;
    private static final String STRUCTURE_FOLDER = "/structures/";
    private static Map<ResourceLocation, TextureSet> sets = Map.of();
    private static Map<ResourceLocation, TextureBatch> batches = Map.of();
    private static int generation;

    public TileTextures() {
//#if MC >= 26.1
        //$$ super(ExtraCodecs.JSON, FileToIdConverter.json("wanderers_journal/tiles"));
//#else
        super(GSON, "wanderers_journal/tiles");
//#endif
    }

    static int generation() {
        return generation;
    }

    static TextureSet unknown() {
        return sets.getOrDefault(UNKNOWN, TextureSet.NONE);
    }

    static TextureSet set(ResourceLocation tile) {
        TextureSet set = sets.get(tile);
        return set != null ? set : unknown();
    }



    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, TextureBatch> newBatches = new HashMap<>();
        Map<ResourceLocation, TextureSet> newSets = new HashMap<>();
        Map<ResourceLocation, TileTextureSpec> definitions = new HashMap<>(JournalApi.tileTextures());
        Map<List<ResourceLocation>, ResourceLocation> rolls = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : prepared.entrySet()) {
            DEFINITION.parse(JsonOps.INSTANCE, entry.getValue()).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Texture set {}: {}", entry.getKey(), error)).ifPresent(definition -> definitions.put(entry.getKey(), definition));
        }
        for (Map.Entry<ResourceLocation, TileTextureSpec> entry : definitions.entrySet()) {
            boolean structure = entry.getValue().textures().stream().anyMatch(texture -> texture.texture().getPath().contains(STRUCTURE_FOLDER));
            newSets.put(entry.getKey(), set(entry.getValue(), structure, rolls, newBatches, manager));
        }
        Map<ResourceLocation, List<ResourceLocation>> groups = new HashMap<>();
        for (Map.Entry<ResourceLocation, TileTextureSpec> entry : definitions.entrySet()) {
            for (ResourceLocation group : entry.getValue().groups()) groups.computeIfAbsent(group, key -> new ArrayList<>()).add(entry.getKey());
        }
        for (Map.Entry<ResourceLocation, TileTextureSpec> entry : definitions.entrySet()) {
            link(entry.getKey(), entry.getValue(), newSets, groups);
        }
        sets = newSets;
        batches = newBatches;
        generation++;
    }

    static TextureBatch composed(TextureBatch sheet, TextureBatch.Grounds grounds) {
        ResourceLocation texture = WanderersJournal.id("tile_over/" + name(sheet) + "/" + name(grounds.side()) + "/" + name(grounds.end()) + "/" + name(grounds.blendSide()) + "/" + name(grounds.blendEnd()) + "/" + name(grounds.blendCorner()));
        TextureBatch composed = TileObjects.composed(texture, sheet.pixels(), pixels(grounds.side()), pixels(grounds.end()), pixels(grounds.blendSide()), pixels(grounds.blendEnd()), pixels(grounds.blendCorner()));
        batches.put(texture, composed);
        return composed;
    }

    private static String name(TextureBatch batch) {
        return batch == null ? "paper" : batch.texture().getNamespace() + "/" + batch.texture().getPath();
    }

    private static TextureBatch.Pixels pixels(TextureBatch batch) {
        return batch == null ? null : batch.pixels();
    }

    private static TextureSet set(TileTextureSpec definition, boolean structure, Map<List<ResourceLocation>, ResourceLocation> rolls, Map<ResourceLocation, TextureBatch> newBatches, ResourceManager manager) {
        List<TextureBatch> variants = new ArrayList<>();
        List<ResourceLocation> textures = new ArrayList<>();
        for (TileTextureSpec.Texture texture : definition.textures()) {
            for (int i = 0; i < texture.weight(); i++) {
                textures.add(texture.texture());
                variants.add(load(texture.texture(), newBatches, manager));
            }
        }
        if (structure || variants.size() == 1) {
            TextureBatch[] all = variants.toArray(TextureBatch[]::new);
            return new TextureSet(all, all, structure);
        }
        TextureBatch rolled = load(rolls.computeIfAbsent(textures, choices -> choices.get(ThreadLocalRandom.current().nextInt(choices.size()))), newBatches, manager);
        TextureBatch[] inside = variants.stream().filter(variant -> variant == rolled || TileObjects.seamsMatch(rolled, variant)).toArray(TextureBatch[]::new);
        TextureBatch[] edge = variants.stream().filter(variant -> variant == rolled || TileObjects.quarterEdgesMatch(rolled, variant)).toArray(TextureBatch[]::new);
        return new TextureSet(inside, edge, false);
    }

    private static TextureBatch load(ResourceLocation texture, Map<ResourceLocation, TextureBatch> newBatches, ResourceManager manager) {
        TextureBatch batch = newBatches.computeIfAbsent(texture, sheet -> TileObjects.sheet(manager, sheet));
        TextureBatch fill = batch.fill();
        if (fill != null) newBatches.putIfAbsent(fill.texture(), fill);
        return batch;
    }

    private static void link(ResourceLocation tile, TileTextureSpec definition, Map<ResourceLocation, TextureSet> all, Map<ResourceLocation, List<ResourceLocation>> groups) {
        TextureSet set = all.get(tile);
        for (Map.Entry<TileRef, TileTextureSpec.Stitch> stitch : definition.stitch().entrySet()) {
            for (TextureSet other : resolve(stitch.getKey(), tile, all, groups)) {
                switch (stitch.getValue()) {
                    case BOTH -> set.stitchBoth(other);
                    case HORIZONTAL -> set.stitchHorizontal(other);
                    case VERTICAL -> set.stitchVertical(other);
                }
            }
        }
        definition.shoreWater().ifPresent(water -> set.shoreOf(resolve(water, tile, all, groups)));
        for (TileRef water : definition.flowsInto()) {
            for (TextureSet other : resolve(water, tile, all, groups)) set.flowInto(other);
        }
    }

    /** The loaded sets a reference names; a group leaves out {@code self}, and names without a definition are skipped. */
    private static List<TextureSet> resolve(TileRef ref, ResourceLocation self, Map<ResourceLocation, TextureSet> all, Map<ResourceLocation, List<ResourceLocation>> groups) {
        List<ResourceLocation> tiles = ref.group() ? groups.getOrDefault(ref.id(), List.of()) : List.of(ref.id());
        return tiles.stream().filter(tile -> !ref.group() || !tile.equals(self)).map(all::get).filter(Objects::nonNull).toList();
    }

//#if MC >= 26.1
    //$$ private static final int CLEARINGS_SIZE = MAX_CLEARINGS * 16 + 16;
//$$
    //$$ static void draw(TargetPass pass, RenderTarget cutoutMask, FloatArrayList circles) {
        //$$ float[] values = circles.elements();
        //$$ int count = circles.size() / 3;
        //$$ TargetPass.Uniform clearings = TargetPass.uniform("TileClearings", CLEARINGS_SIZE, builder -> putClearings(builder, values, count));
        //$$ for (TextureBatch batch : batches.values()) batch.draw(pass, clearings, cutoutMask.getColorTextureView());
    //$$ }
//$$
    //$$ private static void putClearings(Std140Builder builder, float[] values, int count) {
        //$$ for (int i = 0; i < MAX_CLEARINGS; i++) {
            //$$ if (i < count) builder.putVec4(values[i * 3], values[i * 3 + 1], values[i * 3 + 2], 0.0f);
            //$$ else builder.putVec4(0.0f, 0.0f, 0.0f, 0.0f);
        //$$ }
        //$$ builder.putInt(count);
    //$$ }
//#else
    private static final float[] clearings = new float[MAX_CLEARINGS * 3];

    private static ShaderInstance shader;

    /** Draws the emitted batches; {@code circles} holds x, y and radius per clearing, at most {@link #MAX_CLEARINGS} of them. */
    static void draw(Matrix4f pose, int cutoutMask, FloatArrayList circles) {
        circles.getElements(0, clearings, 0, circles.size());
        shader.safeGetUniform("Clearings").set(clearings);
        shader.safeGetUniform("ClearingCount").set(circles.size() / 3);
        RenderSystem.setShaderTexture(2, cutoutMask);
        RenderSystem.setShader(() -> shader);
        for (TextureBatch batch : batches.values()) batch.draw(pose, shader);
    }

    public static void setShader(ShaderInstance loaded) {
        shader = loaded;
    }
//#endif
}
