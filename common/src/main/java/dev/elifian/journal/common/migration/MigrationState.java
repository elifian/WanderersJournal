package dev.elifian.journal.common.migration;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.WanderersJournal;
//$$ import dev.elifian.journal.common.data.MovedSavedData;
//$$ import net.minecraft.core.UUIDUtil;
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

final class MigrationState extends SavedData {

    private static final String NAME = "wanderers_journal_migration";
    private static final String GLOBAL = "global";
    private static final String ATLASES = "atlases";
    private static final String ID = "id";
    private static final String PLAYER = "player";
    private static final String DONE = "done";
//#if MC < 26.1
    private static final Factory<MigrationState> FACTORY = new Factory<>(MigrationState::new, MigrationState::load, null);
//#endif

    private final Map<Integer, UUID> claims = new HashMap<>();
    private final Set<Integer> completed = new HashSet<>();
    private boolean globalDone;

    static MigrationState get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static MigrationState load(CompoundTag tag, HolderLookup.Provider registries) {
        MigrationState state = new MigrationState();
//#if MC >= 26.1
        //$$ state.globalDone = tag.getBooleanOr(GLOBAL, false);
//#else
        state.globalDone = tag.getBoolean(GLOBAL);
//#endif
//#if MC >= 26.1
        //$$ for (Tag entry : tag.getListOrEmpty(ATLASES)) {
//#else
        for (Tag entry : tag.getList(ATLASES, Tag.TAG_COMPOUND)) {
//#endif
            CompoundTag atlas = (CompoundTag) entry;
//#if MC >= 26.1
            //$$ state.claims.put(atlas.getIntOr(ID, 0), atlas.read(PLAYER, UUIDUtil.CODEC).orElseThrow());
//#else
            state.claims.put(atlas.getInt(ID), atlas.getUUID(PLAYER));
//#endif
//#if MC >= 26.1
            //$$ if (atlas.getBooleanOr(DONE, false)) state.completed.add(atlas.getIntOr(ID, 0));
//#else
            if (atlas.getBoolean(DONE)) state.completed.add(atlas.getInt(ID));
//#endif
        }
        return state;
    }

    boolean globalDone() {
        return globalDone;
    }

    void finishGlobal() {
        globalDone = true;
        setDirty();
    }

    @Nullable UUID claimant(int atlasId) {
        return claims.get(atlasId);
    }

    boolean completed(int atlasId) {
        return completed.contains(atlasId);
    }

    void claim(int atlasId, UUID player) {
        if (player.equals(claims.put(atlasId, player))) return;
        setDirty();
    }

    void complete(int atlasId) {
        if (completed.add(atlasId)) setDirty();
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean(GLOBAL, globalDone);
        ListTag atlases = new ListTag();
        for (Map.Entry<Integer, UUID> claim : claims.entrySet()) {
            CompoundTag atlas = new CompoundTag();
            atlas.putInt(ID, claim.getKey());
//#if MC >= 26.1
            //$$ atlas.store(PLAYER, UUIDUtil.CODEC, claim.getValue());
//#else
            atlas.putUUID(PLAYER, claim.getValue());
//#endif
            atlas.putBoolean(DONE, completed.contains(claim.getKey()));
            atlases.add(atlas);
        }
        tag.put(ATLASES, atlases);
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<MigrationState> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), MigrationState::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), null);
    //$$ }
//#endif
}
