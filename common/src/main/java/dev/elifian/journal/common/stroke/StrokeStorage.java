package dev.elifian.journal.common.stroke;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.data.MovedSavedData;
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

public final class StrokeStorage extends SavedData {

    private static final String NAME = "wanderers_journal_strokes";
    private static final String STROKES = "strokes";
    private static final Codec<List<Stroke>> CODEC = Stroke.CODEC.listOf();
//#if MC < 26.1
    private static final Factory<StrokeStorage> FACTORY = new Factory<>(StrokeStorage::new, StrokeStorage::load, DataFixTypes.LEVEL);
//#endif

    private final Map<UUID, Stroke> strokes = new LinkedHashMap<>();

    public static StrokeStorage get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static StrokeStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        StrokeStorage storage = new StrokeStorage();
        if (tag.contains(STROKES)) {
            CODEC.parse(NbtOps.INSTANCE, tag.get(STROKES)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(saved -> saved.forEach(stroke -> storage.strokes.put(stroke.id(), stroke)));
        }
        return storage;
    }

    public @Nullable Stroke get(UUID id) {
        return strokes.get(id);
    }

    public Collection<Stroke> all() {
        return strokes.values();
    }

    public void put(Stroke stroke) {
        strokes.put(stroke.id(), stroke);
        setDirty();
    }

    public @Nullable Stroke remove(UUID id) {
        Stroke removed = strokes.remove(id);
        if (removed != null) setDirty();
        return removed;
    }

    public int count(UUID owner) {
        int count = 0;
        for (Stroke stroke : strokes.values()) if (stroke.owner().equals(owner)) count++;
        return count;
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(STROKES, CODEC.encodeStart(NbtOps.INSTANCE, new ArrayList<>(strokes.values())).getOrThrow());
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<StrokeStorage> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), StrokeStorage::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), DataFixTypes.LEVEL);
    //$$ }
//#endif
}
