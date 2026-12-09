package dev.elifian.journal.common.client.gui;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.gui.JournalToast.Icon;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.notice.JournalNotice;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
//#if MC >= 26.1
//$$ import net.minecraft.resources.FileToIdConverter;
//$$ import net.minecraft.util.ExtraCodecs;
//#endif
//#if MC < 26.1
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
//#endif

//#if MC >= 26.1
//$$ public final class NoticeIcons extends SimpleJsonResourceReloadListener<JsonElement> {
//#else
public final class NoticeIcons extends SimpleJsonResourceReloadListener {
//#endif

//#if MC < 26.1
    private static final Gson GSON = new GsonBuilder().create();
//#endif
    // Snapshot publication: see ServerSettings.
    private static volatile Map<Slot, Icon> fromPacks = Map.of();

    public NoticeIcons() {
//#if MC >= 26.1
        //$$ super(ExtraCodecs.JSON, FileToIdConverter.json("wanderers_journal/notice_icons"));
//#else
        super(GSON, "wanderers_journal/notice_icons");
//#endif
    }

    public static Icon notice(JournalNotice.Kind kind) {
        return get(Slot.valueOf(kind.name()));
    }

    public static Icon discovery() {
        return get(Slot.DISCOVERY);
    }

    public static Icon export() {
        return get(Slot.EXPORT);
    }

    private static Icon get(Slot slot) {
        Icon icon = fromPacks.get(slot);
        return icon != null ? icon : slot.builtIn();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager manager, ProfilerFiller profiler) {
        Map<Slot, Icon> icons = new EnumMap<>(Slot.class);
        for (Map.Entry<ResourceLocation, JsonElement> entry : prepared.entrySet()) {
            ResourceLocation id = entry.getKey();
            Slot slot = id.getNamespace().equals(WanderersJournal.MOD_ID) ? Slot.byKey(id.getPath()) : null;
            if (slot == null) {
                WanderersJournal.LOGGER.warn("Notice icon {} skipped: no such slot", id);
                continue;
            }
            Definition definition = Definition.CODEC.parse(JsonOps.INSTANCE, entry.getValue()).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Notice icon {} skipped: {}", id, error)).orElse(null);
            if (definition == null) continue;
            Icon icon = definition.item().isPresent() ? item(id, definition.item().get()) : sprite(id, definition.sprite().get(), manager);
            if (icon != null) icons.put(slot, icon);
        }
        fromPacks = icons;
    }

    private static Icon item(ResourceLocation id, ResourceLocation itemId) {
        Optional<Item> item = BuiltInRegistries.ITEM.getOptional(itemId);
        if (item.isEmpty()) {
            WanderersJournal.LOGGER.warn("Notice icon {} skipped: unknown item {}", id, itemId);
            return null;
        }
        return Icon.item(item.get());
    }

    private static Icon sprite(ResourceLocation id, ResourceLocation texture, ResourceManager manager) {
        if (manager.getResource(texture).isEmpty()) {
            WanderersJournal.LOGGER.warn("Notice icon {} skipped: texture {} is missing", id, texture);
            return null;
        }
        return Icon.sprite(texture);
    }

    private enum Slot {
        JOURNAL,
        INK,
        MARKERS,
        LINES,
        SCRAPS,
        MAP,
        RUMOR,
        TARGET,
        DISCOVERY,
        EXPORT;

        private static Slot byKey(String key) {
            for (Slot slot : values()) {
                if (slot.name().toLowerCase(Locale.ROOT).equals(key)) return slot;
            }
            return null;
        }

        private Icon builtIn() {
            return switch (this) {
                case JOURNAL, RUMOR, DISCOVERY -> Icon.item(JournalItems.journal());
                case INK -> Icon.item(Items.INK_SAC);
                case MARKERS -> Icon.sprite(JournalSprites.tabIcon("markers"));
                case LINES -> Icon.sprite(JournalSprites.PEN);
                case SCRAPS -> Icon.sprite(JournalSprites.SCISSORS);
                case MAP -> Icon.sprite(JournalSprites.tabIcon("map"));
                case TARGET -> Icon.item(Items.COMPASS);
                case EXPORT -> Icon.sprite(JournalSprites.MAP_EXPORT);
            };
        }
    }

    private record Definition(Optional<ResourceLocation> item, Optional<ResourceLocation> sprite) {

        private static final Codec<Definition> CODEC = RecordCodecBuilder.<Definition>create(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("item").forGetter(Definition::item),
                ResourceLocation.CODEC.optionalFieldOf("sprite").forGetter(Definition::sprite)).apply(instance, Definition::new)).validate(Definition::validated);

        private DataResult<Definition> validated() {
            if (item.isPresent() == sprite.isPresent()) {
                return DataResult.error(() -> "exactly one of item or sprite is required");
            }
            return DataResult.success(this);
        }
    }
}
