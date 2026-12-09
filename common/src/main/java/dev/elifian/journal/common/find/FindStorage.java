package dev.elifian.journal.common.find;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.data.MovedSavedData;
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

final class FindStorage extends SavedData {

    private static final String NAME = "wanderers_journal_finds";
    private static final String PLAYERS = "players";
    private static final String PHOTOS = "photos";
    private static final Codec<Map<UUID, List<ResourceLocation>>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, ResourceLocation.CODEC.listOf());
    private static final Codec<Map<UUID, Map<ResourceLocation, ItemStack>>> PHOTOS_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.unboundedMap(ResourceLocation.CODEC, ItemStack.CODEC));
//#if MC < 26.1
    private static final Factory<FindStorage> FACTORY = new Factory<>(FindStorage::new, FindStorage::load, DataFixTypes.LEVEL);
//#endif

    private final Map<UUID, Set<ResourceLocation>> players = new HashMap<>();
    private final Map<UUID, Map<ResourceLocation, ItemStack>> photos = new HashMap<>();

    static FindStorage get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static FindStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        FindStorage storage = new FindStorage();
        if (tag.contains(PLAYERS)) {
            CODEC.parse(NbtOps.INSTANCE, tag.get(PLAYERS)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(players -> players.forEach((player, finds) -> storage.players.put(player, new LinkedHashSet<>(finds))));
        }
        if (tag.contains(PHOTOS)) {
            PHOTOS_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(PHOTOS)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(photos -> photos.forEach((player, attached) -> storage.photos.put(player, new HashMap<>(attached))));
        }
        return storage;
    }

    Set<ResourceLocation> found(UUID player) {
        return players.getOrDefault(player, Set.of());
    }

    boolean discover(UUID player, ResourceLocation find) {
        if (!players.computeIfAbsent(player, id -> new LinkedHashSet<>()).add(find)) return false;
        setDirty();
        return true;
    }

    boolean forget(UUID player, ResourceLocation find) {
        Set<ResourceLocation> found = players.get(player);
        if (found == null || !found.remove(find)) return false;
        setDirty();
        return true;
    }

    Map<ResourceLocation, ItemStack> photos(UUID player) {
        return photos.getOrDefault(player, Map.of());
    }

    ItemStack attach(UUID player, ResourceLocation find, ItemStack photo) {
        discover(player, find);
        ItemStack previous = photos.computeIfAbsent(player, id -> new HashMap<>()).put(find, photo);
        setDirty();
        return previous == null ? ItemStack.EMPTY : previous;
    }

    ItemStack detach(UUID player, ResourceLocation find) {
        Map<ResourceLocation, ItemStack> attached = photos.get(player);
        ItemStack photo = attached == null ? null : attached.remove(find);
        if (photo == null) return ItemStack.EMPTY;
        setDirty();
        return photo;
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        Map<UUID, List<ResourceLocation>> saved = new HashMap<>();
        players.forEach((player, found) -> saved.put(player, List.copyOf(found)));
        tag.put(PLAYERS, CODEC.encodeStart(NbtOps.INSTANCE, saved).getOrThrow());
        tag.put(PHOTOS, PHOTOS_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), photos).getOrThrow());
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<FindStorage> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), FindStorage::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), DataFixTypes.LEVEL);
    //$$ }
//#endif
}
