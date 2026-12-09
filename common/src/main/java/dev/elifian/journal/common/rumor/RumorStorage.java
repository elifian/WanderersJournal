package dev.elifian.journal.common.rumor;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.data.MovedSavedData;
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

final class RumorStorage extends SavedData {

    private static final String NAME = "wanderers_journal_rumors";
    private static final String PLAYERS = "players";
    private static final Codec<Map<UUID, List<Rumor>>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Rumor.CODEC.listOf());
//#if MC < 26.1
    private static final Factory<RumorStorage> FACTORY = new Factory<>(RumorStorage::new, RumorStorage::load, DataFixTypes.LEVEL);
//#endif

    private final Map<UUID, List<Rumor>> players = new HashMap<>();

    static RumorStorage get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static RumorStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        RumorStorage storage = new RumorStorage();
        if (tag.contains(PLAYERS)) {
            CODEC.parse(NbtOps.INSTANCE, tag.get(PLAYERS)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(players -> players.forEach((player, rumors) -> storage.players.put(player, new ArrayList<>(rumors))));
        }
        return storage;
    }

    Map<UUID, List<Rumor>> all() {
        return players;
    }

    List<Rumor> told(UUID player) {
        return players.getOrDefault(player, List.of());
    }

    boolean has(UUID player, ResourceLocation rumor) {
        for (Rumor told : told(player)) if (told.id().equals(rumor)) return true;
        return false;
    }

    void add(UUID player, Rumor rumor) {
        players.computeIfAbsent(player, id -> new ArrayList<>()).add(rumor);
        setDirty();
    }

    int remove(UUID player, Predicate<Rumor> filter) {
        List<Rumor> told = players.get(player);
        if (told == null) return 0;
        int before = told.size();
        told.removeIf(filter);
        if (told.isEmpty()) players.remove(player);
        int removed = before - told.size();
        if (removed > 0) setDirty();
        return removed;
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(PLAYERS, CODEC.encodeStart(NbtOps.INSTANCE, players).getOrThrow());
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<RumorStorage> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), RumorStorage::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), DataFixTypes.LEVEL);
    //$$ }
//#endif
}
