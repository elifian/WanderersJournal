package dev.elifian.journal.common.item;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.item.ink.JournalInk;
import dev.elifian.journal.common.platform.Services;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import com.mojang.serialization.MapCodec;
//$$ import net.minecraft.resources.ResourceKey;
//#else
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
//#endif

public final class JournalItems {

    public static final ResourceLocation COMPASS_PROPERTY = WanderersJournal.id("compass");
    public static final ResourceLocation OPEN_PROPERTY = WanderersJournal.id("open");

    public static final TagKey<Item> COMPASSES = TagKey.create(Registries.ITEM, WanderersJournal.id("journal_compasses"));

    private static Supplier<? extends Item> journal;
    private static Supplier<? extends DataComponentType<Unit>> compass;
    private static Supplier<? extends DataComponentType<UUID>> journalId;
    private static Supplier<? extends RecipeSerializer<JournalCompassRecipe>> compassRecipe;
    private static Supplier<? extends Item> mapCopyItem;
    private static Supplier<? extends DataComponentType<MapCopy>> mapCopy;
    private static Supplier<? extends RecipeSerializer<MapCopyRecipe>> mapCopyRecipe;
    private static Supplier<? extends Item> mapScrapItem;
    private static Supplier<? extends DataComponentType<MapScrap>> mapScrap;
    private static Supplier<? extends Item> multiDyeItem;
    private static Supplier<? extends DataComponentType<JournalInk>> ink;
    private static Consumer<ItemStack> screenOpener = stack -> {};
    private static BooleanSupplier shiftHeld = () -> false;
    private static Consumer<CustomPacketPayload> serverSender = payload -> {};

    private JournalItems() {
    }

    public static void register() {
        compass = Services.REGISTRY.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "compass",
                () -> DataComponentType.<Unit>builder().persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)).build());
        journalId = Services.REGISTRY.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "journal_id",
                () -> DataComponentType.<UUID>builder().persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC).build());
        journal = Services.REGISTRY.register(BuiltInRegistries.ITEM, "journal", () -> Services.PLATFORM.journalItem(properties("journal").stacksTo(1)));
//#if MC >= 26.1
        //$$ compassRecipe = Services.REGISTRY.register(BuiltInRegistries.RECIPE_SERIALIZER, "journal_with_compass", () -> new RecipeSerializer<>(MapCodec.unit(JournalCompassRecipe.INSTANCE), StreamCodec.unit(JournalCompassRecipe.INSTANCE)));
//#else
        compassRecipe = Services.REGISTRY.register(BuiltInRegistries.RECIPE_SERIALIZER, "journal_with_compass", () -> new SimpleCraftingRecipeSerializer<>(JournalCompassRecipe::new));
//#endif
        mapCopy = Services.REGISTRY.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "map_copy",
                () -> DataComponentType.<MapCopy>builder().persistent(MapCopy.CODEC).networkSynchronized(MapCopy.STREAM_CODEC).build());
        mapCopyItem = Services.REGISTRY.register(BuiltInRegistries.ITEM, "map_copy", () -> new MapCopyItem(properties("map_copy").stacksTo(16)));
//#if MC >= 26.1
        //$$ mapCopyRecipe = Services.REGISTRY.register(BuiltInRegistries.RECIPE_SERIALIZER, "map_copy", () -> new RecipeSerializer<>(MapCodec.unit(MapCopyRecipe.INSTANCE), StreamCodec.unit(MapCopyRecipe.INSTANCE)));
//#else
        mapCopyRecipe = Services.REGISTRY.register(BuiltInRegistries.RECIPE_SERIALIZER, "map_copy", () -> new SimpleCraftingRecipeSerializer<>(MapCopyRecipe::new));
//#endif
        mapScrap = Services.REGISTRY.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "map_scrap",
                () -> DataComponentType.<MapScrap>builder().persistent(MapScrap.CODEC).networkSynchronized(MapScrap.STREAM_CODEC).build());
        mapScrapItem = Services.REGISTRY.register(BuiltInRegistries.ITEM, "map_scrap", () -> new MapScrapItem(properties("map_scrap").stacksTo(1)));
        ink = Services.REGISTRY.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "journal_ink",
                () -> DataComponentType.<JournalInk>builder().persistent(JournalInk.CODEC).networkSynchronized(JournalInk.STREAM_CODEC).build());
        multiDyeItem = Services.REGISTRY.register(BuiltInRegistries.ITEM, "multi_dye", () -> new PrismaticInkItem(properties("multi_dye").stacksTo(16).rarity(Rarity.UNCOMMON)));
    }

    public static void bindScreenOpener(Consumer<ItemStack> opener) {
        screenOpener = opener;
    }

    public static void openScreen(ItemStack stack) {
        screenOpener.accept(stack);
    }

    public static void bindShiftHeld(BooleanSupplier held) {
        shiftHeld = held;
    }

    public static boolean shiftHeld() {
        return shiftHeld.getAsBoolean();
    }

    public static void bindServerSender(Consumer<CustomPacketPayload> sender) {
        serverSender = sender;
    }

    public static void sendToServer(CustomPacketPayload payload) {
        serverSender.accept(payload);
    }

    public static Item journal() {
        return journal.get();
    }

    public static RecipeSerializer<JournalCompassRecipe> compassRecipe() {
        return compassRecipe.get();
    }

    public static Item multiDyeItem() {
        return multiDyeItem.get();
    }

    public static DataComponentType<JournalInk> ink() {
        return ink.get();
    }

    public static Item mapCopyItem() {
        return mapCopyItem.get();
    }

    public static DataComponentType<MapCopy> mapCopy() {
        return mapCopy.get();
    }

    public static RecipeSerializer<MapCopyRecipe> mapCopyRecipe() {
        return mapCopyRecipe.get();
    }

    public static Item mapScrapItem() {
        return mapScrapItem.get();
    }

    public static DataComponentType<MapScrap> mapScrap() {
        return mapScrap.get();
    }

    public static boolean isJournal(ItemStack stack) {
        return stack.is(journal.get());
    }

    public static @Nullable UUID journalId(ItemStack journal) {
        return journal.get(journalId.get());
    }

    public static UUID identify(ItemStack journal) {
        UUID id = journal.get(journalId.get());
        if (id != null) return id;
        id = UUID.randomUUID();
        journal.set(journalId.get(), id);
        return id;
    }

    public static boolean hasCompass(ItemStack stack) {
        return stack.has(compass.get());
    }

    public static ItemStack withCompass(ItemStack journalStack) {
        ItemStack upgraded = journalStack.copyWithCount(1);
        upgraded.set(compass.get(), Unit.INSTANCE);
        return upgraded;
    }

    public static ItemStack find(Player player) {
        Inventory inventory = player.getInventory();
        ItemStack best = prefer(ItemStack.EMPTY, player.getMainHandItem());
        best = prefer(best, player.getOffhandItem());
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) best = prefer(best, inventory.getItem(slot));
        return best;
    }

    private static ItemStack prefer(ItemStack best, ItemStack candidate) {
        if (!isJournal(candidate)) return best;
        if (best.isEmpty() || !hasCompass(best) && hasCompass(candidate)) return candidate;
        return best;
    }

//#if MC >= 26.1
    //$$ private static Item.Properties properties(String name) {
        //$$ return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, WanderersJournal.id(name)));
    //$$ }
//#else
    private static Item.Properties properties(String name) {
        return new Item.Properties();
    }
//#endif
}
