package dev.elifian.journal.common.data;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalData;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
//#if MC >= 26.1
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

final class JournalDataStorage extends SavedData {

    private static final String NAME = "wanderers_journal_data";
    private static final String DATA = "data";
    private static final Codec<Map<String, CompoundTag>> CODEC = Codec.unboundedMap(Codec.STRING, CompoundTag.CODEC);
//#if MC < 26.1
    private static final Factory<JournalDataStorage> FACTORY = new Factory<>(JournalDataStorage::new, JournalDataStorage::load, DataFixTypes.LEVEL);
//#endif

    private final Map<String, CompoundTag> owners = new HashMap<>();

    static JournalDataStorage get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static JournalDataStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        JournalDataStorage storage = new JournalDataStorage();
        if (tag.contains(DATA)) CODEC.parse(NbtOps.INSTANCE, tag.get(DATA)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(storage.owners::putAll);
        return storage;
    }

    <T> Optional<T> get(JournalData<T> data, String owner, HolderLookup.Provider registries) {
        CompoundTag values = owners.get(data.id().toString());
        Tag value = values == null ? null : values.get(owner);
        if (value == null) return Optional.of(data.empty());
        return data.codec().parse(registries.createSerializationContext(NbtOps.INSTANCE), value).resultOrPartial(WanderersJournal.LOGGER::error);
    }

    <T> void put(JournalData<T> data, String owner, T value, HolderLookup.Provider registries) {
        Tag encoded = data.codec().encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), value).getOrThrow();
        owners.computeIfAbsent(data.id().toString(), id -> new CompoundTag()).put(owner, encoded);
        setDirty();
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(DATA, CODEC.encodeStart(NbtOps.INSTANCE, owners).getOrThrow());
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<JournalDataStorage> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), JournalDataStorage::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), DataFixTypes.LEVEL);
    //$$ }
//#endif
}
