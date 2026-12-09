package dev.elifian.journal.common.migration;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.platform.Services;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.OptionalInt;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

public final class AtlasStacks {

    private static final String ANTIQUE_ATLAS = "antiqueatlas";
    private static final ResourceLocation ATLAS_ID = ResourceLocation.fromNamespaceAndPath(ANTIQUE_ATLAS, "atlas_id");

    private static Supplier<DataComponentType<Integer>> migratedId;

    private AtlasStacks() {
    }

    public static void register() {
        migratedId = Services.REGISTRY.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "atlas_id",
                () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        Services.REGISTRY.alias(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(ANTIQUE_ATLAS, "antique_atlas"), WanderersJournal.id("journal"));
        Services.REGISTRY.alias(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(ANTIQUE_ATLAS, "empty_antique_atlas"), WanderersJournal.id("journal"));
        Services.REGISTRY.alias(BuiltInRegistries.DATA_COMPONENT_TYPE, ATLAS_ID, WanderersJournal.id("atlas_id"));
    }

    public static OptionalInt atlasId(ItemStack stack) {
        Integer migrated = stack.get(migratedId.get());
        if (migrated != null) return OptionalInt.of(migrated);
        for (DataComponentType<?> type : stack.getComponentsPatch().split().added().keySet()) {
            if (ATLAS_ID.equals(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type))) return encoded(stack, type);
        }
        return OptionalInt.empty();
    }

    /** Binds a journal to an atlas id, so it opens the map that atlas carries. */
    public static void bind(ItemStack stack, int id) {
        stack.set(migratedId.get(), id);
    }

    public static IntSet atlasIds(ServerPlayer player) {
        IntSet ids = new IntOpenHashSet();
//#if MC >= 26.1
        //$$ for (ItemStack stack : player.getInventory().getNonEquipmentItems()) addTo(ids, stack);
//#else
        for (ItemStack stack : player.getInventory().items) addTo(ids, stack);
//#endif
//#if MC >= 26.1
        //$$ addTo(ids, player.getOffhandItem());
//#else
        for (ItemStack stack : player.getInventory().offhand) addTo(ids, stack);
//#endif
        for (ItemStack stack : player.getEnderChestInventory().getItems()) addTo(ids, stack);
        return ids;
    }

    private static void addTo(IntSet ids, ItemStack stack) {
        if (stack.isEmpty()) return;
        atlasId(stack).ifPresent(ids::add);
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) {
//#if MC >= 26.1
            //$$ bundle.itemCopyStream().forEach(inner -> addTo(ids, inner));
//#else
            for (ItemStack inner : bundle.items()) addTo(ids, inner);
//#endif
        }
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null) {
//#if MC >= 26.1
            //$$ container.nonEmptyItemCopyStream().forEach(inner -> addTo(ids, inner));
//#else
            for (ItemStack inner : container.nonEmptyItems()) addTo(ids, inner);
//#endif
        }
    }

    private static <T> OptionalInt encoded(ItemStack stack, DataComponentType<T> type) {
        T value = stack.get(type);
        if (value == null || type.codec() == null) return OptionalInt.empty();
        return type.codec()
                .encodeStart(NbtOps.INSTANCE, value)
                .result()
                .filter(IntTag.class::isInstance)
                .map(tag -> OptionalInt.of(((IntTag) tag).getAsInt()))
                .orElse(OptionalInt.empty());
    }
}
