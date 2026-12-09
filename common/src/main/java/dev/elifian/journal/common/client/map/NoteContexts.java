package dev.elifian.journal.common.client.map;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.marker.Marker;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.profiling.ProfilerFiller;
//#if MC >= 26.1
//$$ import net.minecraft.resources.FileToIdConverter;
//#endif
//#if MC < 26.1
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
//#endif

//#if MC >= 26.1
//$$ public final class NoteContexts extends SimpleJsonResourceReloadListener<JsonElement> {
//#else
public final class NoteContexts extends SimpleJsonResourceReloadListener {
//#endif

    public static final ResourceLocation DEATH = WanderersJournal.id("death");
    public static final ResourceLocation RUMOR = WanderersJournal.id("rumor");
    public static final ResourceLocation STRUCTURE = WanderersJournal.id("structure");
    public static final Codec<ResourceLocation> KEY_CODEC = Codec.STRING.comapFlatMap(NoteContexts::parseKey, NoteContexts::key);

//#if MC < 26.1
    private static final Gson GSON = new GsonBuilder().create();
//#endif
    private static final int DEFAULT_RADIUS = 160;
    private static final Map<ResourceLocation, NoteContext> BUILT_IN = Map.of(
            DEATH, new NoteContext(DEATH, new Near(Type.MARKER, Optional.of(Marker.DEATH_TAG), Optional.empty(), List.of()), DEFAULT_RADIUS, 0),
            RUMOR, new NoteContext(RUMOR, new Near(Type.RUMOR, Optional.empty(), Optional.empty(), List.of()), DEFAULT_RADIUS, 1),
            STRUCTURE, new NoteContext(STRUCTURE, new Near(Type.STRUCTURE, Optional.empty(), Optional.empty(), List.of()), DEFAULT_RADIUS, 2));
    // Snapshot publication: see ServerSettings.
    private static volatile List<NoteContext> contexts = sorted(BUILT_IN);

    public NoteContexts() {
//#if MC >= 26.1
        //$$ super(ExtraCodecs.JSON, FileToIdConverter.json("wanderers_journal/note_contexts"));
//#else
        super(GSON, "wanderers_journal/note_contexts");
//#endif
    }

    static List<NoteContext> all() {
        return contexts;
    }

    public static String key(ResourceLocation id) {
        return id.getNamespace().equals(WanderersJournal.MOD_ID) ? id.getPath() : id.toString();
    }

    private static DataResult<ResourceLocation> parseKey(String text) {
        return ResourceLocation.read(text.indexOf(':') < 0 ? WanderersJournal.MOD_ID + ":" + text : text);
    }

    private static List<NoteContext> sorted(Map<ResourceLocation, NoteContext> byId) {
        return byId.values().stream().sorted(Comparator.comparingInt(NoteContext::order).thenComparing(NoteContext::id)).toList();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, NoteContext> byId = new HashMap<>(BUILT_IN);
        for (Map.Entry<ResourceLocation, JsonElement> entry : prepared.entrySet()) {
            ResourceLocation id = entry.getKey();
            Definition definition = Definition.CODEC.parse(JsonOps.INSTANCE, entry.getValue()).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Note context {} skipped: {}", id, error)).orElse(null);
            if (definition != null) {
                byId.put(id, new NoteContext(id, definition.near(), definition.radius(), definition.order()));
            }
        }
        contexts = sorted(byId);
    }

    enum Type implements StringRepresentable {
        MARKER("marker"),
        RUMOR("rumor"),
        STRUCTURE("structure");

        private static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

        private final String name;

        Type(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    record Near(Type type, Optional<String> tag, Optional<ResourceLocation> markerType, List<ResourceLocation> tiles) {

        private static final Codec<Near> CODEC = RecordCodecBuilder.<Near>create(instance -> instance.group(
                Type.CODEC.fieldOf("type").forGetter(Near::type),
                ExtraCodecs.NON_EMPTY_STRING.optionalFieldOf("tag").forGetter(Near::tag),
                ResourceLocation.CODEC.optionalFieldOf("marker_type").forGetter(Near::markerType),
                ResourceLocation.CODEC.listOf().optionalFieldOf("tiles", List.of()).forGetter(Near::tiles)).apply(instance, Near::new)).validate(Near::validated);

        boolean accepts(Marker marker) {
            return (tag.isEmpty() || tag.get().equals(marker.tag())) && (markerType.isEmpty() || markerType.get().equals(marker.type()));
        }

        boolean accepts(ResourceLocation tile) {
            return tiles.isEmpty() || tiles.contains(tile);
        }

        private DataResult<Near> validated() {
            if (type == Type.MARKER && tag.isEmpty() && markerType.isEmpty()) {
                return DataResult.error(() -> "a marker context needs a tag or a marker_type");
            }
            if (type != Type.MARKER && (tag.isPresent() || markerType.isPresent())) {
                return DataResult.error(() -> "tag and marker_type only apply to marker contexts");
            }
            if (type != Type.STRUCTURE && !tiles.isEmpty()) {
                return DataResult.error(() -> "tiles only applies to structure contexts");
            }
            return DataResult.success(this);
        }
    }

    record NoteContext(ResourceLocation id, Near near, int radius, int order) {
    }

    private record Definition(Near near, int radius, int order) {

        private static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Near.CODEC.fieldOf("near").forGetter(Definition::near),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("radius", DEFAULT_RADIUS).forGetter(Definition::radius),
                Codec.INT.optionalFieldOf("order", 0).forGetter(Definition::order)).apply(instance, Definition::new));
    }
}
