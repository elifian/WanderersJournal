package dev.elifian.journal.common.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
//#if MC >= 26.1
//$$ import net.minecraft.resources.FileToIdConverter;
//#endif
//#if MC < 26.1
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
//#endif

//#if MC >= 26.1
//$$ public final class TabShapes extends SimpleJsonResourceReloadListener<TabShapes.Definition> {
//#else
public final class TabShapes extends SimpleJsonResourceReloadListener {
//#endif

//#if MC < 26.1
    private static final Gson GSON = new GsonBuilder().create();
//#endif
    // Registration and lookup may come from different threads.
    private static final Map<ResourceLocation, TabShape> REGISTERED = new ConcurrentHashMap<>();
    // Unknown ids already logged; cleared on reload.
    private static final Set<ResourceLocation> WARNED = ConcurrentHashMap.newKeySet();
    // Snapshot publication: see ServerSettings.
    private static volatile Map<ResourceLocation, TabShape> fromPacks = Map.of();

    static {
        register(TabShape.ROUND);
        register(TabShape.NOTCH);
        register(TabShape.STRAIGHT);
    }

    public TabShapes() {
//#if MC >= 26.1
        //$$ super(Definition.CODEC, FileToIdConverter.json("wanderers_journal/tab_shapes"));
//#else
        super(GSON, "wanderers_journal/tab_shapes");
//#endif
    }

    public static void register(TabShape shape) {
        REGISTERED.put(shape.id(), shape);
    }

    public static TabShape get(ResourceLocation id) {
        TabShape shape = fromPacks.get(id);
        if (shape == null) shape = REGISTERED.get(id);
        if (shape != null) return shape;
        if (WARNED.add(id)) WanderersJournal.LOGGER.warn("Unknown tab shape {}, using straight", id);
        return TabShape.STRAIGHT;
    }

    @Override
//#if MC >= 26.1
    //$$ protected void apply(Map<ResourceLocation, Definition> prepared, ResourceManager manager, ProfilerFiller profiler) {
//#else
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
//#endif
        Map<ResourceLocation, TabShape> shapes = new HashMap<>();
//#if MC >= 26.1
        //$$ for (Map.Entry<ResourceLocation, Definition> entry : prepared.entrySet()) {
//#else
        for (Map.Entry<ResourceLocation, JsonElement> entry : prepared.entrySet()) {
//#endif
            ResourceLocation id = entry.getKey();
//#if MC >= 26.1
            //$$ Definition definition = entry.getValue();
//#else
            Definition definition = Definition.CODEC.parse(JsonOps.INSTANCE, entry.getValue()).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Tab shape {} skipped: {}", id, error)).orElse(null);
//#endif
//#if MC < 26.1
            if (definition == null) continue;
//#endif
            ResourceLocation texture = definition.texture().orElseGet(() -> id.withPath("textures/gui/journal/tabs/" + id.getPath() + ".png"));
            if (manager.getResource(texture).isEmpty()) {
                WanderersJournal.LOGGER.warn("Tab shape {} skipped: texture {} is missing", id, texture);
                continue;
            }
            shapes.put(id, new TabShape(id, texture, definition.x(), definition.iconLift()));
        }
        fromPacks = Map.copyOf(shapes);
        WARNED.clear();
    }

    record Definition(Optional<ResourceLocation> texture, int x, int iconLift) {

        private static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("texture").forGetter(Definition::texture),
                Codec.INT.optionalFieldOf("x", -10).forGetter(Definition::x),
                Codec.INT.optionalFieldOf("icon_lift", 1).forGetter(Definition::iconLift)).apply(instance, Definition::new));
    }
}
