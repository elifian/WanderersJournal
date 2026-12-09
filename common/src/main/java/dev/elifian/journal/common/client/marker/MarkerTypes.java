package dev.elifian.journal.common.client.marker;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.marker.MarkerTypeIds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.resources.FileToIdConverter;
//$$ import net.minecraft.util.ExtraCodecs;
//#endif
//#if MC < 26.1
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
//#endif

//#if MC >= 26.1
//$$ public final class MarkerTypes extends SimpleJsonResourceReloadListener<JsonElement> {
//#else
public final class MarkerTypes extends SimpleJsonResourceReloadListener {
//#endif

//#if MC < 26.1
    private static final Gson GSON = new GsonBuilder().create();
//#endif
    private static final MarkerType MISSING = new MarkerType(MarkerTypeIds.FLAG, Kind.ICON, MissingTextureAtlasSprite.getLocation(), Component.empty());
    private static Map<ResourceLocation, MarkerType> types = Map.of();
    private static List<MarkerType> picker = List.of();

    public MarkerTypes() {
//#if MC >= 26.1
        //$$ super(ExtraCodecs.JSON, FileToIdConverter.json("wanderers_journal/markers"));
//#else
        super(GSON, "wanderers_journal/markers");
//#endif
    }

    public static List<MarkerType> all() {
        return picker;
    }

    public static MarkerType get(ResourceLocation id) {
        MarkerType type = types.get(id);
        if (type != null) return type;
        return types.getOrDefault(MarkerTypeIds.FLAG, MISSING);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, MarkerType> newTypes = new HashMap<>();
        Map<ResourceLocation, Integer> orders = new HashMap<>();
        List<MarkerType> newPicker = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : prepared.entrySet()) {
            Definition definition = Definition.CODEC.parse(JsonOps.INSTANCE, entry.getValue()).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Marker type {}: {}", entry.getKey(), error)).orElse(null);
            if (definition == null) continue;
            ResourceLocation id = entry.getKey();
            MarkerType type = new MarkerType(id, definition.kind(), definition.icon().orElse(null), Component.translatable(definition.name()));
            newTypes.put(id, type);
            if (!definition.picker()) continue;
            newPicker.add(type);
            orders.put(id, definition.order());
        }
        newPicker.sort(Comparator.<MarkerType>comparingInt(type -> orders.get(type.id())).thenComparing(type -> type.id().toString()));
        types = newTypes;
        picker = List.copyOf(newPicker);
    }

    public record MarkerType(ResourceLocation id, Kind kind, @Nullable ResourceLocation icon, Component name) {

        public boolean text() {
            return kind == Kind.TEXT;
        }
    }

    public enum Kind implements StringRepresentable {
        ICON("icon"),
        TEXT("text");

        private static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    record Definition(Kind kind, Optional<ResourceLocation> icon, String name, int order, boolean picker) {

        static final Codec<Definition> CODEC = RecordCodecBuilder.<Definition>create(instance -> instance.group(
                Kind.CODEC.optionalFieldOf("kind", Kind.ICON).forGetter(Definition::kind),
                ResourceLocation.CODEC.optionalFieldOf("icon").forGetter(Definition::icon),
                Codec.STRING.fieldOf("name").forGetter(Definition::name),
                Codec.INT.fieldOf("order").forGetter(Definition::order),
                Codec.BOOL.optionalFieldOf("picker", true).forGetter(Definition::picker)
        ).apply(instance, Definition::new)).validate(Definition::validate);

        private static DataResult<Definition> validate(Definition definition) {
            return definition.kind() == Kind.ICON && definition.icon().isEmpty() ? DataResult.error(() -> "an icon marker needs an icon") : DataResult.success(definition);
        }
    }
}
