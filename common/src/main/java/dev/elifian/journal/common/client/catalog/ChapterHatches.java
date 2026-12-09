package dev.elifian.journal.common.client.catalog;

import com.google.gson.JsonElement;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.config.ColorListSetting;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
//#if MC >= 26.1
//$$ import net.minecraft.resources.FileToIdConverter;
//#endif
//#if MC < 26.1
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
//#endif

//#if MC >= 26.1
//$$ public final class ChapterHatches extends SimpleJsonResourceReloadListener<JsonElement> {
//#else
public final class ChapterHatches extends SimpleJsonResourceReloadListener {
//#endif

    public static final int TILE_WIDTH = 32;
    public static final int TILE_HEIGHT = 16;

//#if MC < 26.1
    private static final Gson GSON = new GsonBuilder().create();
//#endif
    private static final ResourceLocation DEFAULT = WanderersJournal.id("default");
    private static final Map<ResourceLocation, Integer> WASH_COLORS = new HashMap<>();
    private static Map<ResourceLocation, List<ResourceLocation>> byChapter = Map.of();
    private static Map<ResourceLocation, List<ResourceLocation>> byDimension = Map.of();
    private static List<ResourceLocation> fallback = List.of();
    private static List<ResourceLocation> samples = List.of();
    private static Map<ResourceLocation, Wash> washes = Map.of();

    public ChapterHatches() {
//#if MC >= 26.1
        //$$ super(ExtraCodecs.JSON, FileToIdConverter.json("wanderers_journal/hatches"));
//#else
        super(GSON, "wanderers_journal/hatches");
//#endif
    }

    public static List<ResourceLocation> forChapter(ResourceLocation chapter) {
        return byChapter.getOrDefault(chapter, List.of());
    }

    public static List<ResourceLocation> forDimension(ResourceLocation dimension) {
        return byDimension.getOrDefault(dimension, fallback);
    }

    public static List<ResourceLocation> samples() {
        return samples;
    }

    public static int wash(ResourceLocation texture) {
        return WASH_COLORS.computeIfAbsent(texture, ChapterHatches::resolveWash);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, List<ResourceLocation>> newByChapter = new HashMap<>();
        Map<ResourceLocation, List<ResourceLocation>> newByDimension = new HashMap<>();
        Map<ResourceLocation, Wash> newWashes = new HashMap<>();
        List<ResourceLocation> newFallback = List.of();
        for (Map.Entry<ResourceLocation, JsonElement> entry : prepared.entrySet()) {
            Definition definition = Definition.CODEC.parse(JsonOps.INSTANCE, entry.getValue()).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Hatch set {} skipped: {}", entry.getKey(), error)).orElse(null);
            if (definition == null) continue;
            for (ResourceLocation chapter : definition.chapters()) newByChapter.put(chapter, definition.textures());
            for (ResourceLocation dimension : definition.dimensions()) {
                newByDimension.put(dimension, definition.textures());
            }
            for (ResourceLocation texture : definition.textures()) newWashes.put(texture, definition.wash());
            if (entry.getKey().equals(DEFAULT)) newFallback = definition.textures();
        }
        byChapter = newByChapter;
        byDimension = newByDimension;
        fallback = newFallback;
        samples = newByDimension.values().stream().map(List::getFirst).distinct().sorted().toList();
        washes = newWashes;
        WASH_COLORS.clear();
    }

    private static int resolveWash(ResourceLocation texture) {
        Wash wash = washes.getOrDefault(texture, Wash.DEFAULT);
        return Math.round(wash.alpha() * 0xFF) << 24 | wash.color().orElseGet(() -> ink(texture));
    }

    private static int ink(ResourceLocation texture) {
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(texture); NativeImage image = NativeImage.read(stream)) {
            long red = 0;
            long green = 0;
            long blue = 0;
            long weight = 0;
            for (int pixel : image.getPixelsRGBA()) {
                int alpha = pixel >>> 24;
                red += (pixel & 0xFF) * alpha;
                green += (pixel >> 8 & 0xFF) * alpha;
                blue += (pixel >> 16 & 0xFF) * alpha;
                weight += alpha;
            }
            if (weight == 0) return JournalPalette.INK & 0xFFFFFF;
            return (int) (red / weight) << 16 | (int) (green / weight) << 8 | (int) (blue / weight);
        } catch (IOException exception) {
            return JournalPalette.INK & 0xFFFFFF;
        }
    }

    record Wash(Optional<Integer> color, float alpha) {

        static final Wash DEFAULT = new Wash(Optional.empty(), 0.3f);
        private static final MapCodec<Wash> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ColorListSetting.HEX_CODEC.optionalFieldOf("wash_color").forGetter(Wash::color),
                Codec.floatRange(0.0f, 1.0f).optionalFieldOf("wash_alpha", DEFAULT.alpha()).forGetter(Wash::alpha)).apply(instance, Wash::new));
    }

    record Definition(List<ResourceLocation> chapters, List<ResourceLocation> dimensions, List<ResourceLocation> textures, Wash wash) {

        static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("chapters", List.of()).forGetter(Definition::chapters),
                ResourceLocation.CODEC.listOf().optionalFieldOf("dimensions", List.of()).forGetter(Definition::dimensions),
                ExtraCodecs.nonEmptyList(ResourceLocation.CODEC.listOf()).fieldOf("textures").forGetter(Definition::textures),
                Wash.CODEC.forGetter(Definition::wash)).apply(instance, Definition::new));
    }
}
