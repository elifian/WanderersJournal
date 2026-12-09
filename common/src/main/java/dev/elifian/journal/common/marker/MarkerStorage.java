package dev.elifian.journal.common.marker;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.marker.block.BlockMark;
import dev.elifian.journal.common.marker.block.BlockMarkers;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.data.MovedSavedData;
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

public final class MarkerStorage extends SavedData {

    private static final String NAME = "wanderers_journal_markers";
    private static final String MARKERS = "markers";
    private static final String PINS = "pins";
    private static final String BLOCK_MARKS = "block_marks";
    private static final Codec<List<Marker>> CODEC = Marker.CODEC.listOf();
    private static final Codec<Map<UUID, List<UUID>>> PINS_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, UUIDUtil.CODEC.listOf());
    private static final Codec<Map<UUID, BlockMark>> BLOCK_MARKS_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, BlockMark.CODEC);
//#if MC < 26.1
    private static final Factory<MarkerStorage> FACTORY = new Factory<>(MarkerStorage::new, MarkerStorage::load, DataFixTypes.LEVEL);
//#endif

    private final Map<UUID, Marker> markers = new LinkedHashMap<>();
    private final Map<UUID, Set<UUID>> pins = new HashMap<>();
    private final Map<UUID, BlockMark> blockMarks = new HashMap<>();
    private final Map<ResourceKey<Level>, Long2ObjectMap<Long2ObjectMap<UUID>>> blockMarkers = new HashMap<>();
    private final Object2IntMap<UUID> blockOwners = new Object2IntOpenHashMap<>();

    public static MarkerStorage get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static MarkerStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        MarkerStorage storage = new MarkerStorage();
        if (tag.contains(MARKERS)) {
            CODEC.parse(NbtOps.INSTANCE, tag.get(MARKERS)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(saved -> saved.forEach(marker -> storage.store(storage.canonical(marker))));
        }
        if (tag.contains(PINS)) {
            PINS_CODEC.parse(NbtOps.INSTANCE, tag.get(PINS)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(saved -> saved.forEach((player, ids) -> storage.pins.put(player, new LinkedHashSet<>(ids.stream().limit(MarkerRules.MAX_PINS).toList()))));
        }
        if (tag.contains(BLOCK_MARKS)) {
            BLOCK_MARKS_CODEC.parse(NbtOps.INSTANCE, tag.get(BLOCK_MARKS)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(storage.blockMarks::putAll);
        }
        return storage;
    }

    private Marker canonical(Marker marker) {
        if (marker.automatic() && marker.tag().isEmpty() && marker.type().equals(MarkerTypeIds.GRAVE)) {
            setDirty();
            return new Marker(marker.id(), marker.type(), marker.label(), marker.dim(), marker.x(), marker.z(), marker.owner(), marker.visibility(), true, Marker.DEATH_TAG, marker.size(), marker.angle(), marker.spaced(), marker.color(), marker.description(), marker.journal());
        }
        if (MarkerTypeIds.isOwn(marker.type())) return marker;
        setDirty();
        return marker.with(MarkerTypeIds.fromAtlas(marker.type()), marker.label(), marker.visibility(), marker.size(), marker.angle(), marker.spaced(), marker.color(), marker.description());
    }

    public @Nullable Marker get(UUID id) {
        return markers.get(id);
    }

    public Collection<Marker> all() {
        return markers.values();
    }

    public void put(Marker marker) {
        store(marker);
        setDirty();
    }

    private void store(Marker marker) {
        Marker previous = markers.put(marker.id(), marker);
        if (previous != null) unindex(previous);
        BlockPos block = BlockMarkers.position(marker.tag());
        if (block == null) return;
        blockMarkers.computeIfAbsent(marker.dim(),
                dimension -> new Long2ObjectOpenHashMap<>()).computeIfAbsent(ChunkPos.asLong(block), chunk -> new Long2ObjectOpenHashMap<>()).put(block.asLong(), marker.id());
        blockOwners.mergeInt(marker.owner(), 1, Integer::sum);
    }

    private void unindex(Marker marker) {
        BlockPos block = BlockMarkers.position(marker.tag());
        if (block == null) return;
        Long2ObjectMap<Long2ObjectMap<UUID>> chunks = blockMarkers.get(marker.dim());
        long chunk = ChunkPos.asLong(block);
        Long2ObjectMap<UUID> positions = chunks.get(chunk);
        if (positions != null && positions.remove(block.asLong(), marker.id()) && positions.isEmpty()) {
            chunks.remove(chunk);
        }
        blockOwners.mergeInt(marker.owner(), -1, Integer::sum);
    }

    public @Nullable Marker remove(UUID id) {
        Marker removed = markers.remove(id);
        if (removed == null) return null;
        unindex(removed);
        blockMarks.remove(id);
        setDirty();
        return removed;
    }

    public @Nullable UUID blockMarker(ResourceKey<Level> dimension, BlockPos pos) {
        Long2ObjectMap<Long2ObjectMap<UUID>> chunks = blockMarkers.get(dimension);
        Long2ObjectMap<UUID> positions = chunks == null ? null : chunks.get(ChunkPos.asLong(pos));
        return positions == null ? null : positions.get(pos.asLong());
    }

    public boolean hasBlockMarkers(ResourceKey<Level> dimension) {
        Long2ObjectMap<Long2ObjectMap<UUID>> chunks = blockMarkers.get(dimension);
        return chunks != null && !chunks.isEmpty();
    }

    public List<UUID> blockMarkers() {
        List<UUID> ids = new ArrayList<>();
        for (Long2ObjectMap<Long2ObjectMap<UUID>> chunks : blockMarkers.values()) {
            for (Long2ObjectMap<UUID> positions : chunks.values()) ids.addAll(positions.values());
        }
        return ids;
    }

    public List<UUID> blockMarkers(ResourceKey<Level> dimension, long chunk) {
        Long2ObjectMap<Long2ObjectMap<UUID>> chunks = blockMarkers.get(dimension);
        Long2ObjectMap<UUID> positions = chunks == null ? null : chunks.get(chunk);
        return positions == null ? List.of() : List.copyOf(positions.values());
    }

    public int blockMarkerCount(UUID owner) {
        return blockOwners.getInt(owner);
    }

    public @Nullable BlockMark blockMark(UUID marker) {
        return blockMarks.get(marker);
    }

    public void setBlockMark(UUID marker, BlockMark mark) {
        blockMarks.put(marker, mark);
        setDirty();
    }

    public List<UUID> pins(UUID player) {
        return List.copyOf(pins.getOrDefault(player, Set.of()));
    }

    public boolean setPinned(UUID player, UUID marker, boolean pinned) {
        Set<UUID> set = pins.computeIfAbsent(player, id -> new LinkedHashSet<>());
        boolean changed = pinned ? set.add(marker) : set.remove(marker);
        if (changed) setDirty();
        return changed;
    }

    public Set<UUID> dropPins(UUID marker) {
        Set<UUID> affected = new HashSet<>();
        for (Map.Entry<UUID, Set<UUID>> entry : pins.entrySet()) {
            if (entry.getValue().remove(marker)) affected.add(entry.getKey());
        }
        if (!affected.isEmpty()) setDirty();
        return affected;
    }

    public int countManual(UUID owner) {
        int count = 0;
        for (Marker marker : markers.values()) if (marker.owner().equals(owner) && !marker.automatic()) count++;
        return count;
    }

    public List<Marker> tagged(UUID owner, String tag) {
        List<Marker> found = new ArrayList<>();
        for (Marker marker : markers.values()) {
            if (marker.owner().equals(owner) && marker.tag().equals(tag)) found.add(marker);
        }
        return found;
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(MARKERS, CODEC.encodeStart(NbtOps.INSTANCE, new ArrayList<>(markers.values())).getOrThrow());
        Map<UUID, List<UUID>> savedPins = new HashMap<>();
        pins.forEach((player, ids) -> {
            if (!ids.isEmpty()) savedPins.put(player, List.copyOf(ids));
        });
        tag.put(PINS, PINS_CODEC.encodeStart(NbtOps.INSTANCE, savedPins).getOrThrow());
        tag.put(BLOCK_MARKS, BLOCK_MARKS_CODEC.encodeStart(NbtOps.INSTANCE, blockMarks).getOrThrow());
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<MarkerStorage> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), MarkerStorage::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), DataFixTypes.LEVEL);
    //$$ }
//#endif
}
