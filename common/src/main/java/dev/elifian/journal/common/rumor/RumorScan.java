package dev.elifian.journal.common.rumor;

import dev.elifian.journal.common.map.ChunkClassifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.3
//$$ import net.minecraft.world.level.biome.BiomeResolver;
//#else
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
//#endif

final class RumorScan implements Runnable {

    private static final int BIOME_STEP = 64;
    private static final int DEEP_BIOME_OFFSET = 16;
    private static final int STRUCTURE_BIOME_STEP = 16;
    // Probe steps per worker turn before the scan requeues itself, so other searches on the single worker thread are not starved.
    private static final int STEPS_PER_TURN = 256;

    // Filled by the worker thread, drained by the server thread.
    private final ConcurrentLinkedQueue<Candidate> candidates = new ConcurrentLinkedQueue<>();
    private final Executor worker;
    private final ChunkGeneratorStructureState structureState;
//#if MC >= 26.3
    //$$ private final BiomeResolver biomes;
//#else
    private final BiomeSource biomeSource;
    private final Climate.Sampler sampler;
//#endif
    private final int minY;
    private final int maxY;
    private final int originX;
    private final int originZ;
    private final long minSquared;
    private final long maxSquared;
    private final List<Probe> probes = new ArrayList<>();
    // reach and exhausted are written by the worker thread and read by the server thread; cancelled is written by the server thread and read by the worker.
    private volatile double reach;
    private volatile boolean exhausted;
    private volatile boolean cancelled;

    RumorScan(ServerLevel level, RumorTarget target, int originX, int originZ, int minDistance, int maxDistance, Executor worker) {
        this.worker = worker;
        this.structureState = level.getChunkSource().getGeneratorState();
//#if MC >= 26.3
        //$$ this.biomes = level.getChunkSource().getGenerator().getBiomeSource().createCachingResolver(level.getChunkSource().randomState());
//#else
        this.biomeSource = level.getChunkSource().getGenerator().getBiomeSource();
//#endif
//#if MC < 26.3
        this.sampler = level.getChunkSource().randomState().sampler();
//#endif
        this.minY = level.getMinBuildHeight();
//#if MC >= 26.1
        //$$ this.maxY = level.getMaxY() + 1;
//#else
        this.maxY = level.getMaxBuildHeight();
//#endif
        this.originX = originX;
        this.originZ = originZ;
        this.minSquared = (long) minDistance * minDistance;
        this.maxSquared = (long) maxDistance * maxDistance;
        switch (target) {
            case RumorTarget.OfStructure structure -> addStructures(level, structure);
            case RumorTarget.OfBiome biome -> probes.add(new BiomeProbe(biome, ChunkClassifier.seaLevel(level)));
            case RumorTarget.AtPositions positions -> probes.add(new PositionProbe(positions.positions()));
        }
    }

    @Override
    public void run() {
        for (int steps = 0; steps < STEPS_PER_TURN; steps++) {
            if (cancelled) return;
            Probe nearest = null;
            for (Probe probe : probes) {
                if (nearest == null || probe.reach() < nearest.reach()) nearest = probe;
            }
            if (nearest == null || square(nearest.reach()) > maxSquared) {
                exhausted = true;
                return;
            }
            reach = nearest.reach();
            nearest.probe();
        }
        worker.execute(this);
    }

    double reach() {
        return reach;
    }

    boolean exhausted() {
        return exhausted;
    }

    void drainTo(Collection<Candidate> into) {
        for (Candidate candidate = candidates.poll(); candidate != null; candidate = candidates.poll()) {
            into.add(candidate);
        }
    }

    void cancel() {
        cancelled = true;
    }

    boolean inBounds(int x, int z) {
        long distance = squaredDistance(x, z);
        return distance >= minSquared && distance <= maxSquared;
    }

    long squaredDistance(int x, int z) {
        long dx = x - originX;
        long dz = z - originZ;
        return dx * dx + dz * dz;
    }

    static long square(double distance) {
        return distance >= Integer.MAX_VALUE ? Long.MAX_VALUE : (long) (distance * distance);
    }

    private void addStructures(ServerLevel level, RumorTarget.OfStructure target) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<Holder<Structure>> structures = new ArrayList<>();
        if (target.id().tag()) {
            registry.getTag(TagKey.create(Registries.STRUCTURE, target.id().id())).ifPresent(tag -> tag.forEach(structures::add));
        } else {
            registry.getHolder(ResourceKey.create(Registries.STRUCTURE, target.id().id())).ifPresent(structures::add);
        }
        Map<StructurePlacement, Set<Holder<Structure>>> placements = new LinkedHashMap<>();
        for (Holder<Structure> structure : structures) {
            for (StructurePlacement placement : structureState.getPlacementsForStructure(structure)) {
                placements.computeIfAbsent(placement, key -> new LinkedHashSet<>()).add(structure);
            }
        }
        placements.forEach((placement, placed) -> {
            if (placement instanceof RandomSpreadStructurePlacement spread) {
                probes.add(new SpreadProbe(spread, placed));
            } else if (placement instanceof ConcentricRingsStructurePlacement rings) {
                probes.add(new RingProbe(rings, placed));
            }
        });
    }

    private void offerChunk(ChunkPos chunk, StructurePlacement placement, Set<Holder<Structure>> structures) {
        BlockPos pos = placement.getLocatePos(chunk);
        if (!inBounds(pos.getX(), pos.getZ()) || !placement.isStructureChunk(structureState, chunk.x, chunk.z)) return;
        Set<Holder<Structure>> fitting = fitting(chunk, structures);
        if (!fitting.isEmpty()) {
            candidates.add(new StructureChunk(chunk, placement, fitting, squaredDistance(pos.getX(), pos.getZ())));
        }
    }

    private Set<Holder<Structure>> fitting(ChunkPos chunk, Set<Holder<Structure>> structures) {
        int quartX = QuartPos.fromBlock(chunk.getMiddleBlockX());
        int quartZ = QuartPos.fromBlock(chunk.getMiddleBlockZ());
        Set<Holder<Structure>> fitting = new LinkedHashSet<>();
        for (int y = minY; y < maxY && fitting.size() < structures.size(); y += STRUCTURE_BIOME_STEP) {
            Holder<Biome> biome = noiseBiome(quartX, QuartPos.fromBlock(y), quartZ);
            for (Holder<Structure> structure : structures) {
                if (structure.value().biomes().contains(biome)) fitting.add(structure);
            }
        }
        return fitting;
    }

    private void offerSpot(int x, int z) {
        if (inBounds(x, z)) candidates.add(new Spot(x, z, squaredDistance(x, z)));
    }

    private static int ringSize(int ring) {
        return ring == 0 ? 1 : ring * 8;
    }

    private static int ringX(int ring, int step) {
        if (ring == 0) return 0;
        int side = ring * 2;
        int along = step % side;
        return switch (step / side) {
            case 0 -> -ring + along;
            case 1 -> ring;
            case 2 -> ring - along;
            default -> -ring;
        };
    }

    private static int ringZ(int ring, int step) {
        if (ring == 0) return 0;
        int side = ring * 2;
        int along = step % side;
        return switch (step / side) {
            case 0 -> -ring;
            case 1 -> -ring + along;
            case 2 -> ring;
            default -> ring - along;
        };
    }

    sealed interface Candidate {

        long distanceSquared();
    }

    record StructureChunk(ChunkPos chunk, StructurePlacement placement, Set<Holder<Structure>> structures, long distanceSquared) implements Candidate {
    }

    record Spot(int x, int z, long distanceSquared) implements Candidate {
    }

    private interface Probe {

        double reach();

        void probe();
    }

    private final class SpreadProbe implements Probe {

        private final RandomSpreadStructurePlacement placement;
        private final Set<Holder<Structure>> structures;
        private final int originChunkX = SectionPos.blockToSectionCoord(originX);
        private final int originChunkZ = SectionPos.blockToSectionCoord(originZ);
        private int ring;
        private int step;

        private SpreadProbe(RandomSpreadStructurePlacement placement, Set<Holder<Structure>> structures) {
            this.placement = placement;
            this.structures = structures;
        }

        @Override
        public double reach() {
            return Math.max(0, ring - 1) * placement.spacing() * (double) SectionPos.SECTION_SIZE;
        }

        @Override
        public void probe() {
            int spacing = placement.spacing();
            ChunkPos chunk = placement.getPotentialStructureChunk(structureState.getLevelSeed(), originChunkX + spacing * ringX(ring, step), originChunkZ + spacing * ringZ(ring, step));
            if (++step >= ringSize(ring)) {
                ring++;
                step = 0;
            }
            offerChunk(chunk, placement, structures);
        }
    }

    private final class RingProbe implements Probe {

        private final ConcentricRingsStructurePlacement placement;
        private final Set<Holder<Structure>> structures;
        private @Nullable List<ChunkPos> chunks;
        private int next;

        private RingProbe(ConcentricRingsStructurePlacement placement, Set<Holder<Structure>> structures) {
            this.placement = placement;
            this.structures = structures;
        }

        private List<ChunkPos> chunks() {
            if (chunks == null) {
                List<ChunkPos> positions = structureState.getRingPositionsFor(placement);
                chunks = positions == null ? List.of() : positions.stream().sorted(Comparator.comparingLong(chunk -> squaredDistance(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ()))).toList();
            }
            return chunks;
        }

        @Override
        public double reach() {
            if (next >= chunks().size()) return Double.MAX_VALUE;
            ChunkPos chunk = chunks().get(next);
            return Math.max(0.0, Math.sqrt(squaredDistance(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ())) - SectionPos.SECTION_SIZE);
        }

        @Override
        public void probe() {
            offerChunk(chunks().get(next++), placement, structures);
        }
    }

    private final class BiomeProbe implements Probe {

        private final RumorTarget.OfBiome target;
        private final int[] quartHeights;
        private int ring;
        private int step;

        private BiomeProbe(RumorTarget.OfBiome target, int seaLevel) {
            this.target = target;
            this.quartHeights = new int[]{QuartPos.fromBlock(seaLevel), QuartPos.fromBlock(minY + DEEP_BIOME_OFFSET)};
        }

        @Override
        public double reach() {
            return ring * (double) BIOME_STEP;
        }

        @Override
        public void probe() {
            int x = originX + BIOME_STEP * ringX(ring, step);
            int z = originZ + BIOME_STEP * ringZ(ring, step);
            if (++step >= ringSize(ring)) {
                ring++;
                step = 0;
            }
            if (!inBounds(x, z)) return;
            for (int quartY : quartHeights) {
                if (target.matches(noiseBiome(QuartPos.fromBlock(x), quartY, QuartPos.fromBlock(z)))) {
                    offerSpot(x, z);
                    return;
                }
            }
        }
    }

    private final class PositionProbe implements Probe {

        private final List<ColumnPos> positions;
        private int next;

        private PositionProbe(List<ColumnPos> positions) {
            this.positions = positions.stream().sorted(Comparator.comparingLong(pos -> squaredDistance(pos.x(), pos.z()))).toList();
        }

        @Override
        public double reach() {
            if (next >= positions.size()) return Double.MAX_VALUE;
            ColumnPos pos = positions.get(next);
            return Math.sqrt(squaredDistance(pos.x(), pos.z()));
        }

        @Override
        public void probe() {
            ColumnPos pos = positions.get(next++);
            offerSpot(pos.x(), pos.z());
        }
    }
//#if MC >= 26.3
//$$
    //$$ private Holder<Biome> noiseBiome(int quartX, int quartY, int quartZ) {
        //$$ return biomes.getNoiseBiome(quartX, quartY, quartZ);
    //$$ }
//#else

    private Holder<Biome> noiseBiome(int quartX, int quartY, int quartZ) {
        return biomeSource.getNoiseBiome(quartX, quartY, quartZ, sampler);
    }
//#endif
}
