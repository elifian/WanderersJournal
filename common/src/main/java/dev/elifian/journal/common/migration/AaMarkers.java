package dev.elifian.journal.common.migration;

import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerSettings;
import dev.elifian.journal.common.marker.MarkerStorage;
import dev.elifian.journal.common.marker.MarkerTypeIds;
import dev.elifian.journal.common.marker.Visibility;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
//#if MC >= 26.1
//$$ import com.google.gson.JsonParser;
//$$ import com.mojang.serialization.JsonOps;
//$$ import net.minecraft.network.chat.ComponentSerialization;
//#endif

final class AaMarkers {

    private AaMarkers() {
    }

    static Visibility atlasVisibility() {
        Visibility configured = MarkerSettings.current().defaultVisibility();
        return configured == Visibility.PRIVATE ? Visibility.TEAM : configured;
    }

    static ResourceLocation type(String markerType) {
        ResourceLocation atlas = ResourceLocation.tryParse(markerType);
        return atlas == null ? MarkerTypeIds.FLAG : MarkerTypeIds.fromAtlas(atlas);
    }

    static int importAll(MinecraftServer server, CompoundTag data, String scope, UUID owner, Visibility visibility) {
        MarkerStorage storage = MarkerStorage.get(server);
        int count = 0;
//#if MC >= 26.1
        //$$ for (Tag worldEntry : data.getListOrEmpty("worldMap")) {
//#else
        for (Tag worldEntry : data.getList("worldMap", Tag.TAG_COMPOUND)) {
//#endif
            CompoundTag world = (CompoundTag) worldEntry;
//#if MC >= 26.1
            //$$ ResourceLocation dimensionId = ResourceLocation.tryParse(world.getStringOr("worldID", ""));
//#else
            ResourceLocation dimensionId = ResourceLocation.tryParse(world.getString("worldID"));
//#endif
            if (dimensionId == null) continue;
            ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
//#if MC >= 26.1
            //$$ ListTag markers = world.getListOrEmpty("markers");
//#else
            ListTag markers = world.getList("markers", Tag.TAG_COMPOUND);
//#endif
            for (int i = 0; i < markers.size(); i++) {
                CompoundTag marker = markers.getCompound(i);
//#if MC >= 26.1
                //$$ UUID id = UUID.nameUUIDFromBytes((scope + ":" + marker.getIntOr("id", 0)).getBytes(StandardCharsets.UTF_8));
//#else
                UUID id = UUID.nameUUIDFromBytes((scope + ":" + marker.getInt("id")).getBytes(StandardCharsets.UTF_8));
//#endif
//#if MC >= 26.1
                //$$ storage.put(new Marker(id, type(marker.getStringOr("markerType", "")), label(server, marker.getStringOr("label", "")), dimension, marker.getIntOr("x", 0), marker.getIntOr("y", 0), owner, visibility, false, ""));
//#else
                storage.put(new Marker(id, type(marker.getString("markerType")), label(server, marker.getString("label")), dimension, marker.getInt("x"), marker.getInt("y"), owner, visibility, false, ""));
//#endif
                count++;
            }
        }
        return count;
    }

    private static String label(MinecraftServer server, String json) {
//#if MC >= 26.1
        //$$ Component component = json.isEmpty() ? null : ComponentSerialization.CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(json)).result().orElse(null);
//#else
        Component component = json.isEmpty() ? null : Component.Serializer.fromJson(json, server.registryAccess());
//#endif
        return component == null ? "" : Marker.fitLabel(component.getString());
    }
}
