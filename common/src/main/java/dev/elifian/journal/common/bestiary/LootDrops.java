package dev.elifian.journal.common.bestiary;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import dev.elifian.journal.common.WanderersJournal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootTable;

final class LootDrops {

    private static final ResourceLocation ITEM = ResourceLocation.withDefaultNamespace("item");
    private static final ResourceLocation TAG = ResourceLocation.withDefaultNamespace("tag");
    private static final ResourceLocation LOOT_TABLE = ResourceLocation.withDefaultNamespace("loot_table");

    private final MinecraftServer server;
    private final Set<ResourceLocation> drops = new LinkedHashSet<>();
    private final Set<ResourceKey<LootTable>> visited = new HashSet<>();

    private LootDrops(MinecraftServer server) {
        this.server = server;
    }

    static List<ResourceLocation> of(MinecraftServer server, ResourceKey<LootTable> table) {
        LootDrops walker = new LootDrops(server);
        walker.walk(table);
        return new ArrayList<>(walker.drops);
    }

    private void walk(ResourceKey<LootTable> key) {
        if (!visited.add(key)) return;
        LootTable table = server.reloadableRegistries().getLootTable(key);
        LootTable.DIRECT_CODEC.encodeStart(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), table).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(this::walkTable);
    }

    private void walkTable(JsonElement table) {
        for (JsonElement pool : GsonHelper.getAsJsonArray(table.getAsJsonObject(), "pools", new JsonArray())) {
            for (JsonElement entry : GsonHelper.getAsJsonArray(pool.getAsJsonObject(), "entries", new JsonArray())) {
                walkEntry(entry.getAsJsonObject());
            }
        }
    }

    private void walkEntry(JsonObject entry) {
        for (JsonElement child : GsonHelper.getAsJsonArray(entry, "children", new JsonArray())) {
            walkEntry(child.getAsJsonObject());
        }
        ResourceLocation type = ResourceLocation.tryParse(GsonHelper.getAsString(entry, "type", ""));
        if (ITEM.equals(type)) addItem(ResourceLocation.tryParse(GsonHelper.getAsString(entry, "name", "")));
        else if (TAG.equals(type)) addTag(ResourceLocation.tryParse(GsonHelper.getAsString(entry, "name", "")));
        else if (LOOT_TABLE.equals(type)) walkReference(entry.get("value"));
    }

    private void walkReference(JsonElement value) {
        if (value == null) return;
        if (value.isJsonObject()) {
            walkTable(value);
            return;
        }
        ResourceLocation id = ResourceLocation.tryParse(value.getAsString());
        if (id != null) walk(ResourceKey.create(Registries.LOOT_TABLE, id));
    }

    private void addItem(ResourceLocation id) {
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) drops.add(id);
    }

    private void addTag(ResourceLocation id) {
        if (id == null) return;
        BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, id)).ifPresent(tag -> {
            for (Holder<Item> holder : tag) holder.unwrapKey().ifPresent(key -> drops.add(key.location()));
        });
    }
}
