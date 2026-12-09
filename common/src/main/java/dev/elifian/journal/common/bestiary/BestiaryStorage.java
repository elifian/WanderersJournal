package dev.elifian.journal.common.bestiary;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import java.util.HashMap;
import java.util.Map;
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

final class BestiaryStorage extends SavedData {

    private static final String NAME = "wanderers_journal_bestiary";
    private static final String JOURNALS = "journals";
    private static final Codec<Map<UUID, PlayerBestiary>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, PlayerBestiary.CODEC);
//#if MC < 26.1
    private static final Factory<BestiaryStorage> FACTORY = new Factory<>(BestiaryStorage::new, BestiaryStorage::load, DataFixTypes.LEVEL);
//#endif

    private final Map<UUID, PlayerBestiary> players = new HashMap<>();

    static BestiaryStorage get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static BestiaryStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        BestiaryStorage storage = new BestiaryStorage();
        if (tag.contains(JOURNALS)) {
            CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get(JOURNALS)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(storage.players::putAll);
        }
        return storage;
    }

    boolean discover(UUID player, ResourceLocation entity, CompoundTag look) {
        PlayerBestiary journal = journal(player);
        if (!journal.discovered.add(entity)) return false;
        if (!look.isEmpty()) journal.looks.put(entity, look);
        setDirty();
        return true;
    }

    boolean remember(UUID player, ResourceLocation entity, CompoundTag look) {
        if (look.isEmpty() || journal(player).looks.putIfAbsent(entity, look) != null) return false;
        setDirty();
        return true;
    }

    boolean remembers(UUID player, ResourceLocation entity) {
        PlayerBestiary journal = players.get(player);
        return journal != null && journal.looks.containsKey(entity);
    }

    ItemStack attach(UUID player, ResourceLocation entity, ItemStack photo) {
        PlayerBestiary journal = journal(player);
        ItemStack previous = journal.photos.put(entity, photo);
        journal.discovered.add(entity);
        setDirty();
        return previous == null ? ItemStack.EMPTY : previous;
    }

    ItemStack detach(UUID player, ResourceLocation entity) {
        PlayerBestiary journal = players.get(player);
        ItemStack photo = journal == null ? null : journal.photos.remove(entity);
        if (photo == null) return ItemStack.EMPTY;
        setDirty();
        return photo;
    }

    boolean forget(UUID player, ResourceLocation entity) {
        PlayerBestiary journal = players.get(player);
        if (journal == null || !journal.discovered.remove(entity)) return false;
        journal.looks.remove(entity);
        setDirty();
        return true;
    }

    PlayerBestiary journal(UUID player) {
        return players.computeIfAbsent(player, id -> new PlayerBestiary());
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(JOURNALS, CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), players).getOrThrow());
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<BestiaryStorage> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), BestiaryStorage::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), DataFixTypes.LEVEL);
    //$$ }
//#endif
}
