package dev.elifian.journal.common.migration;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.Visibility;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
//#if MC < 26.1
import net.minecraft.nbt.Tag;
//#endif

public final class AaMigration {

    private static final int CLAIM_CHECK_TICKS = 20;
    private static final int GROUPS_PER_TICK = 8;

    private static @Nullable AaMigration current;

    private final MinecraftServer server;
    private final MigrationState state;
    private final AaTileMapping mapping;
    private final List<AtlasImport> jobs = new ArrayList<>();
    private final IntSet withoutFiles = new IntOpenHashSet();

    private AaMigration(MinecraftServer server) {
        this.server = server;
        state = MigrationState.get(server);
        mapping = new AaTileMapping(server);
    }

    public static void start(MinecraftServer server) {
        current = new AaMigration(server);
    }

    public static void stop() {
        current = null;
    }

    public static void tick() {
        if (current != null) current.run();
    }

    private void run() {
        long tick = server.getTickCount();
        if (!state.globalDone() && MapServer.current() != null) importGlobal();
        if (tick % CLAIM_CHECK_TICKS == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) claim(player);
        }
        runJobs();
    }

    private void importGlobal() {
        int markers = 0;
        for (AaFiles.DimensionFile file : AaFiles.find(server, AaFiles.GLOBAL_MARKERS)) {
            CompoundTag data = AaFiles.read(file.path());
            if (data != null && data.getInt("aaVersion") >= 4) {
                markers += AaMarkers.importAll(server, data, "global@" + file.dimension().location(), Marker.SERVER_OWNER, Visibility.PUBLIC);
            }
        }
        int tiles = 0;
        MapServer map = MapServer.current();
        for (AaFiles.DimensionFile file : AaFiles.find(server, AaFiles.GLOBAL_TILES)) {
            CompoundTag data = AaFiles.read(file.path());
            ServerLevel level = server.getLevel(file.dimension());
            if (data == null || level == null) continue;
//#if MC >= 26.1
            //$$ ListTag entries = data.getListOrEmpty("tiles");
//#else
            ListTag entries = data.getList("tiles", Tag.TAG_COMPOUND);
//#endif
            for (int i = 0; i < entries.size(); i++) {
                CompoundTag entry = entries.getCompound(i);
//#if MC >= 26.1
                //$$ ResourceLocation tile = mapping.resolve(entry.getStringOr("id", ""));
//#else
                ResourceLocation tile = mapping.resolve(entry.getString("id"));
//#endif
                if (tile == null) continue;
//#if MC >= 26.1
                //$$ map.importTile(level, entry.getIntOr("x", 0), entry.getIntOr("y", 0), tile);
//#else
                map.importTile(level, entry.getInt("x"), entry.getInt("y"), tile);
//#endif
                tiles++;
            }
        }
        state.finishGlobal();
        WanderersJournal.LOGGER.info("Imported Antique Atlas global data: {} markers, {} tile overrides", markers, tiles);
    }

    private void claim(ServerPlayer player) {
        for (int atlasId : AtlasStacks.atlasIds(player)) {
            UUID claimant = state.claimant(atlasId);
            if (state.completed(atlasId) || claimant != null && !claimant.equals(player.getUUID()) || running(atlasId) || withoutFiles.contains(atlasId)) {
                continue;
            }
            List<AaFiles.DimensionFile> files = AaFiles.atlas(server, atlasId);
            if (files.isEmpty()) {
                withoutFiles.add(atlasId);
                continue;
            }
            state.claim(atlasId, player.getUUID());
            int markers = importMarkers(atlasId, player.getUUID());
            WanderersJournal.LOGGER.info("Antique Atlas {} claimed by {}: {} markers", atlasId, player.getGameProfile().getName(), markers);
            jobs.add(new AtlasImport(atlasId, player.getUUID(), files));
        }
    }

    private boolean running(int atlasId) {
        for (AtlasImport job : jobs) if (job.atlasId == atlasId) return true;
        return false;
    }

    private int importMarkers(int atlasId, UUID owner) {
        int count = 0;
        for (AaFiles.DimensionFile file : AaFiles.markers(server, atlasId)) {
            CompoundTag data = AaFiles.read(file.path());
            if (data != null && data.getInt("aaVersion") >= 4) {
                count += AaMarkers.importAll(server, data, "atlas" + atlasId + "@" + file.dimension().location(), owner, AaMarkers.atlasVisibility());
            }
        }
        return count;
    }

    private void runJobs() {
        for (int i = jobs.size() - 1; i >= 0; i--) {
            AtlasImport job = jobs.get(i);
            if (!job.step(server, mapping, GROUPS_PER_TICK)) continue;
            state.complete(job.atlasId);
            jobs.remove(i);
            WanderersJournal.LOGGER.info("Antique Atlas {} imported: {} chunks, {} without a tile", job.atlasId, job.chunks, job.unmapped);
        }
    }
}
