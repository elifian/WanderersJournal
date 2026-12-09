package dev.elifian.journal.common.client.marker;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.datagen.CodecFilesProvider;
import dev.elifian.journal.common.marker.MarkerTypeIds;
import dev.elifian.journal.common.rumor.RumorEntry;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

public final class ShippedMarkerTypes {

    private ShippedMarkerTypes() {
    }

    public static DataProvider provider(PackOutput output) {
        return new CodecFilesProvider<>(output, PackOutput.Target.RESOURCE_PACK, "wanderers_journal/markers", MarkerTypes.Definition.CODEC, ShippedMarkerTypes::declare);
    }

    private static void declare(BiConsumer<ResourceLocation, MarkerTypes.Definition> types) {
        icon(types, MarkerTypeIds.FLAG, 0, true);
        icon(types, MarkerTypeIds.HOUSE, 1, true);
        icon(types, MarkerTypeIds.CAVE, 2, true);
        icon(types, MarkerTypeIds.PORTAL, 3, true);
        icon(types, MarkerTypeIds.GRAVE, 4, true);
        icon(types, MarkerTypeIds.SKULL, 5, true);
        icon(types, MarkerTypeIds.CROSS, 6, true);
        icon(types, WanderersJournal.id("question"), 7, true);
        types.accept(MarkerTypeIds.TITLE, new MarkerTypes.Definition(MarkerTypes.Kind.TEXT, Optional.empty(), name(MarkerTypeIds.TITLE), 8, true));
        icon(types, RumorEntry.MARKER, 100, false);
    }

    private static void icon(BiConsumer<ResourceLocation, MarkerTypes.Definition> types, ResourceLocation id, int order, boolean picker) {
        types.accept(id, new MarkerTypes.Definition(MarkerTypes.Kind.ICON, Optional.of(id.withPath(path -> "textures/gui/markers/" + path + ".png")), name(id), order, picker));
    }

    private static String name(ResourceLocation id) {
        return "marker." + id.getNamespace() + ".type." + id.getPath();
    }
}
