package dev.elifian.journal.common.client.gui;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
//#if MC >= 26.1
//$$ import net.minecraft.resources.FileToIdConverter;
//$$ import net.minecraft.util.ExtraCodecs;
//#endif
//#if MC < 26.1
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
//#endif

//#if MC >= 26.1
//$$ public final class Typefaces extends SimpleJsonResourceReloadListener<JsonElement> {
//#else
public final class Typefaces extends SimpleJsonResourceReloadListener {
//#endif

//#if MC < 26.1
    private static final Gson GSON = new GsonBuilder().create();
//#endif
    private static final Map<ResourceLocation, JournalTypeface> BUILT_IN = Map.of(JournalTypeface.PIXEL.id(), JournalTypeface.PIXEL, JournalTypeface.SCRIPT.id(), JournalTypeface.SCRIPT, JournalTypeface.VANILLA.id(), JournalTypeface.VANILLA);
    // Unknown ids already logged; concurrent because lookups come from any thread.
    private static final Set<ResourceLocation> WARNED = ConcurrentHashMap.newKeySet();
    // Both snapshots are swapped by the resource reload; ids is derived from loaded and written right after it.
    private static volatile Map<ResourceLocation, JournalTypeface> loaded = BUILT_IN;
    private static volatile List<ResourceLocation> ids = sorted(BUILT_IN);

    public Typefaces() {
//#if MC >= 26.1
        //$$ super(ExtraCodecs.JSON, FileToIdConverter.json("wanderers_journal/typefaces"));
//#else
        super(GSON, "wanderers_journal/typefaces");
//#endif
    }

    public static List<ResourceLocation> ids() {
        return ids;
    }

    public static JournalTypeface get(ResourceLocation id) {
        JournalTypeface typeface = loaded.get(id);
        if (typeface != null) return typeface;
        if (WARNED.add(id)) {
            WanderersJournal.LOGGER.warn("Unknown typeface {}, using {}", id, JournalTypeface.PIXEL.id());
        }
        return JournalTypeface.PIXEL;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, JournalTypeface> typefaces = new HashMap<>(BUILT_IN);
        for (Map.Entry<ResourceLocation, JsonElement> entry : prepared.entrySet()) {
            ResourceLocation id = entry.getKey();
            Definition definition = Definition.CODEC.parse(JsonOps.INSTANCE, entry.getValue()).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Typeface {} skipped: {}", id, error)).orElse(null);
            if (definition == null) continue;
            if (manager.getResource(definition.font().withPath(path -> "font/" + path + ".json")).isEmpty()) {
                WanderersJournal.LOGGER.warn("Typeface {} skipped: font {} is missing", id, definition.font());
                continue;
            }
            typefaces.put(id, new JournalTypeface(id, definition.font(), definition.name(), definition.order()));
        }
        loaded = Map.copyOf(typefaces);
        ids = sorted(typefaces);
        WARNED.clear();
        JournalFonts.refresh();
    }

    private static List<ResourceLocation> sorted(Map<ResourceLocation, JournalTypeface> typefaces) {
        return typefaces.values().stream().sorted(Comparator.comparingInt(JournalTypeface::order).thenComparing(JournalTypeface::id)).map(JournalTypeface::id).toList();
    }

    private record Definition(ResourceLocation font, String name, int order) {

        private static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("font").forGetter(Definition::font),
                Codec.STRING.fieldOf("name").forGetter(Definition::name),
                Codec.INT.optionalFieldOf("order", 100).forGetter(Definition::order)).apply(instance, Definition::new));
    }
}
