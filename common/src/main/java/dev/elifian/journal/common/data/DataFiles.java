package dev.elifian.journal.common.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.elifian.journal.common.WanderersJournal;
import java.io.IOException;
import java.io.Reader;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

public final class DataFiles {

    private static final Preparer UNCHANGED = (id, json) -> {};

    private DataFiles() {
    }

    @FunctionalInterface
    public interface Preparer {

        void prepare(ResourceLocation id, JsonElement json) throws IOException;
    }

    public static <T> void load(ResourceManager manager, FileToIdConverter files, String kind, Codec<T> codec, BiConsumer<ResourceLocation, T> sink) {
        load(manager, files, kind, codec, UNCHANGED, sink);
    }

    /** Files are visited in path order, so later paths override earlier ones in the sink. */
    public static <T> void load(ResourceManager manager, FileToIdConverter files, String kind, Codec<T> codec, Preparer preparer, BiConsumer<ResourceLocation, T> sink) {
        for (Map.Entry<ResourceLocation, Resource> file : new TreeMap<>(files.listMatchingResources(manager)).entrySet()) {
            ResourceLocation id = files.fileToId(file.getKey());
            T parsed = read(kind, file.getKey(), file.getValue(), codec, json -> preparer.prepare(id, json));
            if (parsed != null) sink.accept(id, parsed);
        }
    }

    public static <T> @Nullable T read(String kind, ResourceLocation file, Resource resource, Codec<T> codec) {
        return read(kind, file, resource, codec, json -> {});
    }

    public static void writeId(ResourceLocation id, JsonElement json) {
        if (json instanceof JsonObject object) object.addProperty("id", id.toString());
    }

    /** Undoes {@link #writeId} for generated files, whose id is their file name. */
    public static void removeId(JsonElement json) {
        if (json instanceof JsonObject object) object.remove("id");
    }

    private static <T> @Nullable T read(String kind, ResourceLocation file, Resource resource, Codec<T> codec, JsonPreparer preparer) {
        try (Reader reader = resource.openAsReader()) {
            JsonElement json = JsonParser.parseReader(reader);
            preparer.prepare(json);
            return codec.parse(JsonOps.INSTANCE, json).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Skipping {} file {} from {}: {}", kind, file, resource.sourcePackId(), error)).orElse(null);
        } catch (IOException | JsonParseException | IllegalStateException exception) {
            WanderersJournal.LOGGER.warn("Skipping unreadable {} file {} from {}", kind, file, resource.sourcePackId(), exception);
            return null;
        }
    }

    @FunctionalInterface
    private interface JsonPreparer {

        void prepare(JsonElement json) throws IOException;
    }
}
