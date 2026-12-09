package dev.elifian.journal.common.rumor;

import dev.elifian.journal.common.map.MapServer;
import java.util.ArrayDeque;
import java.util.Set;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jetbrains.annotations.Nullable;

final class RumorSearch {

    private final ServerLevel level;
    private final RumorScan scan;
    private final ArrayDeque<RumorScan.Candidate> candidates = new ArrayDeque<>();
    private @Nullable String owner;
    private @Nullable ColumnPos found;
    private long foundSquared = Long.MAX_VALUE;

    private RumorSearch(ServerLevel level, RumorScan scan) {
        this.level = level;
        this.scan = scan;
    }

    static RumorSearch start(ServerLevel level, RumorTarget target, int originX, int originZ, int minDistance, int maxDistance, Executor worker) {
        RumorScan scan = new RumorScan(level, target, originX, originZ, minDistance, maxDistance, worker);
        worker.execute(scan);
        return new RumorSearch(level, scan);
    }

    ServerLevel level() {
        return level;
    }

    @Nullable ColumnPos found() {
        return found;
    }

    int foundDistance() {
        return (int) Math.round(Math.sqrt(foundSquared));
    }

    void cancel() {
        scan.cancel();
    }

    boolean step(ServerPlayer player, Allowance allowance) {
        MapServer map = MapServer.current();
        owner = map == null ? null : map.owner(player);
        boolean exhausted = scan.exhausted();
        double reach = scan.reach();
        scan.drainTo(candidates);
        while (!candidates.isEmpty()) {
            if (allowance.spent() || !confirm(candidates.peek(), allowance)) return false;
            candidates.poll();
        }
        boolean over = exhausted || found != null && foundSquared <= RumorScan.square(reach);
        if (over) scan.cancel();
        return over;
    }

    private boolean confirm(RumorScan.Candidate candidate, Allowance allowance) {
        if (candidate.distanceSquared() >= foundSquared) return true;
        return switch (candidate) {
            case RumorScan.Spot spot -> {
                offer(spot.x(), spot.z());
                yield true;
            }
            case RumorScan.StructureChunk structure -> checkStructures(structure.chunk(), structure.placement(), structure.structures(), allowance);
        };
    }

    private boolean acceptable(int x, int z) {
        if (!scan.inBounds(x, z)) return false;
        MapServer map = MapServer.current();
        return owner == null || map == null || !map.knows(owner, level.dimension(), SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
    }

    private void offer(int x, int z) {
        long distance = scan.squaredDistance(x, z);
        if (distance >= foundSquared || !acceptable(x, z)) return;
        found = new ColumnPos(x, z);
        foundSquared = distance;
    }

    private boolean checkStructures(ChunkPos chunk, StructurePlacement placement, Set<Holder<Structure>> structures, Allowance allowance) {
        BlockPos guess = placement.getLocatePos(chunk);
        if (!acceptable(guess.getX(), guess.getZ())) return true;
        StructureManager manager = level.structureManager();
        for (Holder<Structure> structure : structures) {
            StructureCheckResult result = manager.checkStructurePresence(chunk, structure.value(), placement, false);
            if (result == StructureCheckResult.START_NOT_PRESENT) continue;
            if (result == StructureCheckResult.START_PRESENT) {
                offer(guess.getX(), guess.getZ());
                return true;
            }
            ChunkAccess access;
            if (RumorSettings.current().generateStarts()) {
                if (allowance.chunkGenerated) return false;
                allowance.chunkGenerated = true;
                access = level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS);
            } else {
                access = level.getChunkSource().getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS, false);
                if (access == null) continue;
            }
//#if MC >= 26.3
            //$$ StructureStart start = manager.getStartForStructure(structure.value(), access);
//#else
            StructureStart start = manager.getStartForStructure(SectionPos.bottomOf(access), structure.value(), access);
//#endif
//#if MC >= 26.4
            //$$ if (start != null) {
//#else
            if (start != null && start.isValid()) {
//#endif
                BlockPos pos = placement.getLocatePos(start.getChunkPos());
                offer(pos.getX(), pos.getZ());
                return true;
            }
        }
        return true;
    }

    static final class Allowance {

        private final long deadline;
        private boolean chunkGenerated;

        Allowance(long nanos) {
            this.deadline = System.nanoTime() + nanos;
        }

        boolean spent() {
            return System.nanoTime() - deadline >= 0;
        }
    }
}
