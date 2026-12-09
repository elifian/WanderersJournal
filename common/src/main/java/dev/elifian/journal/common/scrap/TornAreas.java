package dev.elifian.journal.common.scrap;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.data.MovedSavedData;
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

public final class TornAreas extends SavedData {

    public static final int MAX_PER_OWNER = 1024;

    private static final String NAME = "wanderers_journal_torn";
    private static final String OWNERS = "owners";
    private static final Codec<Map<String, List<TornPatch>>> CODEC = Codec.unboundedMap(Codec.STRING, TornPatch.CODEC.listOf());
//#if MC < 26.1
    private static final Factory<TornAreas> FACTORY = new Factory<>(TornAreas::new, TornAreas::load, DataFixTypes.LEVEL);
//#endif

    private final Map<String, List<TornPatch>> owners = new HashMap<>();
    private final Object2IntOpenHashMap<String> revisions = new Object2IntOpenHashMap<>();

    public static TornAreas get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static TornAreas load(CompoundTag tag, HolderLookup.Provider registries) {
        TornAreas torn = new TornAreas();
        if (tag.contains(OWNERS)) {
            CODEC.parse(NbtOps.INSTANCE, tag.get(OWNERS)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(saved -> saved.forEach((owner, patches) -> torn.owners.put(owner, new ArrayList<>(patches))));
        }
        return torn;
    }

    public List<TornPatch> of(String owner) {
        List<TornPatch> patches = owners.get(owner);
        return patches == null ? List.of() : patches.stream().map(TornPatch::copy).toList();
    }

    public int revision(String owner) {
        return revisions.getInt(owner);
    }

    public void add(String owner, TornPatch patch, int maxChunks) {
        List<TornPatch> patches = owners.computeIfAbsent(owner, key -> new ArrayList<>());
        patches.add(patch);
        int chunks = 0;
        for (TornPatch torn : patches) chunks += torn.cells().cardinality();
        while (patches.size() > 1 && (patches.size() > MAX_PER_OWNER || chunks > maxChunks)) {
            chunks -= patches.removeFirst().cells().cardinality();
        }
        changed(owner);
    }

    public boolean overlaps(String owner, ScrapArea area) {
        for (TornPatch patch : owners.getOrDefault(owner, List.of())) {
            if (patch.overlaps(area)) return true;
        }
        return false;
    }

    public boolean explored(String owner, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
        List<TornPatch> patches = owners.get(owner);
        if (patches == null) return false;
        Iterator<TornPatch> iterator = patches.iterator();
        while (iterator.hasNext()) {
            TornPatch patch = iterator.next();
            if (!patch.dimension().equals(dimension) || !patch.heal(chunkX, chunkZ)) continue;
            if (patch.healed()) iterator.remove();
            if (patches.isEmpty()) owners.remove(owner);
            changed(owner);
            return true;
        }
        return false;
    }

    public int heal(String owner, ScrapArea area) {
        List<TornPatch> patches = owners.get(owner);
        if (patches == null) return 0;
        int healed = 0;
        Iterator<TornPatch> iterator = patches.iterator();
        while (iterator.hasNext()) {
            TornPatch patch = iterator.next();
            healed += patch.heal(area);
            if (patch.healed()) iterator.remove();
        }
        if (patches.isEmpty()) owners.remove(owner);
        if (healed > 0) changed(owner);
        return healed;
    }

    private void changed(String owner) {
        revisions.addTo(owner, 1);
        setDirty();
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(OWNERS, CODEC.encodeStart(NbtOps.INSTANCE, owners).getOrThrow());
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<TornAreas> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), TornAreas::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), DataFixTypes.LEVEL);
    //$$ }
//#endif
}
