package dev.elifian.journal.common.map;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Objects;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.WanderersJournal;
//$$ import dev.elifian.journal.common.data.MovedSavedData;
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

public final class TileOverrides extends SavedData {

    private static final String NAME = "wanderers_journal_tile_overrides";
    private static final String OVERRIDES = "overrides";
    private static final String CHUNK = "chunk";
    private static final String TILE = "tile";
//#if MC < 26.1
    private static final Factory<TileOverrides> FACTORY = new Factory<>(TileOverrides::new, TileOverrides::load, null);
//#endif

    private final Long2ObjectOpenHashMap<ResourceLocation> tiles = new Long2ObjectOpenHashMap<>();

    public static TileOverrides get(ServerLevel level) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(level, type(level.registryAccess()), NAME);
//#else
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static TileOverrides load(CompoundTag tag, HolderLookup.Provider registries) {
        TileOverrides overrides = new TileOverrides();
//#if MC >= 26.1
        //$$ for (Tag entry : tag.getListOrEmpty(OVERRIDES)) {
//#else
        for (Tag entry : tag.getList(OVERRIDES, Tag.TAG_COMPOUND)) {
//#endif
            CompoundTag override = (CompoundTag) entry;
//#if MC >= 26.1
            //$$ ResourceLocation tile = ResourceLocation.tryParse(override.getStringOr(TILE, ""));
//#else
            ResourceLocation tile = ResourceLocation.tryParse(override.getString(TILE));
//#endif
//#if MC >= 26.1
            //$$ if (tile != null) overrides.tiles.put(override.getLongOr(CHUNK, 0L), tile);
//#else
            if (tile != null) overrides.tiles.put(override.getLong(CHUNK), tile);
//#endif
        }
        return overrides;
    }

    public @Nullable ResourceLocation tile(ChunkPos chunk) {
        return tiles.get(chunk.toLong());
    }

    boolean set(ChunkPos chunk, @Nullable ResourceLocation tile) {
        ResourceLocation previous = tile == null ? tiles.remove(chunk.toLong()) : tiles.put(chunk.toLong(), tile);
        if (Objects.equals(previous, tile)) return false;
        setDirty();
        return true;
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag overrides = new ListTag();
        for (Long2ObjectMap.Entry<ResourceLocation> entry : tiles.long2ObjectEntrySet()) {
            CompoundTag override = new CompoundTag();
            override.putLong(CHUNK, entry.getLongKey());
            override.putString(TILE, entry.getValue().toString());
            overrides.add(override);
        }
        tag.put(OVERRIDES, overrides);
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<TileOverrides> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), TileOverrides::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), null);
    //$$ }
//#endif
}
