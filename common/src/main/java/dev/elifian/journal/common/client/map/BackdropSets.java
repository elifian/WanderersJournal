package dev.elifian.journal.common.client.map;

import com.google.gson.JsonElement;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
//$$ public final class BackdropSets extends SimpleJsonResourceReloadListener<JsonElement> {
//#else
public final class BackdropSets extends SimpleJsonResourceReloadListener {
//#endif

    static final int MAX_MOTIF = 32;

//#if MC < 26.1
    private static final Gson GSON = new GsonBuilder().create();
//#endif
    private static final ResourceLocation DEFAULT = WanderersJournal.id("default");
    private static Map<ResourceLocation, List<Motif>> byDimension = Map.of();
    private static List<Motif> fallback = List.of();

    public BackdropSets() {
//#if MC >= 26.1
        //$$ super(ExtraCodecs.JSON, FileToIdConverter.json("wanderers_journal/backdrops"));
//#else
        super(GSON, "wanderers_journal/backdrops");
//#endif
    }

    static List<Motif> forDimension(ResourceLocation dimension) {
        return byDimension.getOrDefault(dimension, fallback);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Optional<Motif>> motifs = new HashMap<>();
        Map<ResourceLocation, List<Motif>> newByDimension = new HashMap<>();
        List<Motif> newFallback = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : prepared.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            Definition definition = Definition.CODEC.parse(JsonOps.INSTANCE, entry.getValue()).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Backdrop set {} skipped: {}", entry.getKey(), error)).orElse(null);
            if (definition == null) continue;
            List<Motif> textures = definition.textures().stream().flatMap(texture -> motifs.computeIfAbsent(texture,
                    id -> Motif.read(manager, id)).stream()).toList();
            for (ResourceLocation dimension : definition.dimensions()) {
                newByDimension.computeIfAbsent(dimension, key -> new ArrayList<>()).addAll(textures);
            }
            if (entry.getKey().equals(DEFAULT)) newFallback.addAll(textures);
        }
        byDimension = newByDimension;
        fallback = newFallback;
    }

    record Motif(ResourceLocation texture, int textureWidth, int textureHeight, int u, int v, int width, int height) {

        private static Optional<Motif> read(ResourceManager manager, ResourceLocation texture) {
            try (InputStream input = manager.open(texture); NativeImage image = NativeImage.read(input)) {
                return bounds(texture, image);
            } catch (IOException exception) {
                WanderersJournal.LOGGER.warn("Backdrop motif {} could not be read: {}", texture, exception.toString());
                return Optional.empty();
            }
        }

        private static Optional<Motif> bounds(ResourceLocation texture, NativeImage image) {
            int minX = image.getWidth();
            int minY = image.getHeight();
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    if (image.getPixelRGBA(x, y) >>> 24 == 0) continue;
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
            int width = maxX - minX + 1;
            int height = maxY - minY + 1;
            if (maxX < 0 || width > MAX_MOTIF || height > MAX_MOTIF) {
                WanderersJournal.LOGGER.warn("Backdrop motif {} skipped: its painted part must be 1 to {} pixels on each side", texture, MAX_MOTIF);
                return Optional.empty();
            }
            return Optional.of(new Motif(texture, image.getWidth(), image.getHeight(), minX, minY, width, height));
        }
    }

    record Definition(List<ResourceLocation> dimensions, List<ResourceLocation> textures) {

        static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("dimensions", List.of()).forGetter(Definition::dimensions),
                ExtraCodecs.nonEmptyList(ResourceLocation.CODEC.listOf()).fieldOf("textures").forGetter(Definition::textures)).apply(instance, Definition::new));
    }
}
