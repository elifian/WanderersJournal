package dev.elifian.journal.common.datagen;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

/** Writes Java-declared entries as JSON files with the codec their loader parses. */
public final class CodecFilesProvider<T> implements DataProvider {

    private final PackOutput.PathProvider paths;
    private final String folder;
    private final Codec<T> codec;
    private final FileForm<T> fileForm;
    private final Consumer<BiConsumer<ResourceLocation, T>> entries;

    public CodecFilesProvider(PackOutput output, PackOutput.Target target, String folder, Codec<T> codec, Consumer<BiConsumer<ResourceLocation, T>> entries) {
        this(output, target, folder, codec, (entry, json) -> {}, entries);
    }

    /** {@code fileForm} undoes what the loader adds to the file before decoding, such as the injected {@code id}. */
    public CodecFilesProvider(PackOutput output, PackOutput.Target target, String folder, Codec<T> codec, FileForm<T> fileForm, Consumer<BiConsumer<ResourceLocation, T>> entries) {
        this.paths = output.createPathProvider(target, folder);
        this.folder = folder;
        this.codec = codec;
        this.fileForm = fileForm;
        this.entries = entries;
    }

    @FunctionalInterface
    public interface FileForm<T> {

        void apply(T entry, JsonElement json);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        Map<ResourceLocation, T> declared = new LinkedHashMap<>();
        entries.accept((id, entry) -> {
            if (declared.put(id, entry) != null) {
                throw new IllegalStateException("Duplicate " + folder + " entry " + id);
            }
        });
        return CompletableFuture.allOf(declared.entrySet().stream().map(entry -> DataProvider.saveStable(output, encode(entry.getValue()), paths.json(entry.getKey()))).toArray(CompletableFuture[]::new));
    }

    private JsonElement encode(T entry) {
        JsonElement json = codec.encodeStart(JsonOps.INSTANCE, entry).getOrThrow();
        fileForm.apply(entry, json);
        return json;
    }

    @Override
    public String getName() {
        return "Wanderer's Journal " + folder;
    }
}
