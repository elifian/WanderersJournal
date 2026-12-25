package dev.elifian.journal.common.map;

import dev.elifian.journal.common.map.rules.MapRules;
import dev.elifian.journal.common.map.rules.StructureRule;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import org.jetbrains.annotations.Nullable;

final class StructureTiles {

    private static final Map<StructurePoolElement, Optional<Template>> TEMPLATES = new WeakHashMap<>();

    private ResourceLocation tile;
    private int priority = Integer.MIN_VALUE;

    private StructureTiles() {
    }

    static @Nullable ResourceLocation match(ServerLevel level, LevelChunk chunk, MapRules rules) {
        if (!rules.hasStructures() || chunk.getAllReferences().isEmpty()) return null;
        StructureTiles best = new StructureTiles();
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        ChunkPos chunkPos = chunk.getPos();
//#if MC >= 26.3
        //$$ for (StructureStart start : level.structureManager().startsForStructure(chunkPos.x(), chunkPos.z(), structure -> true)) {
//#else
        for (StructureStart start : level.structureManager().startsForStructure(chunkPos, structure -> true)) {
//#endif
//#if MC < 26.4
            if (!start.isValid()) continue;
//#endif
            Holder<Structure> structure = registry.wrapAsHolder(start.getStructure());
            for (StructurePiece piece : start.getPieces()) {
                if (!piece.getBoundingBox().intersects(chunkPos.getMinBlockX(), chunkPos.getMinBlockZ(), chunkPos.getMaxBlockX(), chunkPos.getMaxBlockZ())) {
                    continue;
                }
                best.consider(rules.structuresForPiece(BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType())), structure, piece, chunkPos);
                Template template = template(level, piece);
                if (template != null) {
                    best.consider(rules.structuresForPiece(template.id()), structure, piece, chunkPos);
                    for (String word : template.words()) best.consider(rules.structuresForPieceWord(word), structure, piece, chunkPos);
                }
                best.consider(rules.structuresWithoutPieces(), structure, piece, chunkPos);
            }
        }
        return best.tile;
    }

    private void consider(List<StructureRule> rules, Holder<Structure> structure, StructurePiece piece, ChunkPos chunkPos) {
        for (StructureRule rule : rules) {
            if (rule.priority() <= priority && tile != null) continue;
            if (!rule.matchesStructure(structure)) continue;
            boolean xAxis = alongX(piece);
            if (!covers(piece.getBoundingBox(), chunkPos, rule.span(), xAxis)) continue;
            tile = rule.tile(xAxis);
            priority = rule.priority();
        }
    }

    private static boolean covers(BoundingBox box, ChunkPos chunkPos, boolean span, boolean xAxis) {
        BlockPos center = box.getCenter();
        int centerX = SectionPos.blockToSectionCoord(center.getX());
        int centerZ = SectionPos.blockToSectionCoord(center.getZ());
//#if MC >= 26.1
        //$$ int chunkX = chunkPos.x();
//#else
        int chunkX = chunkPos.x;
//#endif
//#if MC >= 26.1
        //$$ int chunkZ = chunkPos.z();
//#else
        int chunkZ = chunkPos.z;
//#endif
        if (centerX == chunkX && centerZ == chunkZ) return true;
        if (!span) return false;
        if (xAxis) {
            return centerZ == chunkZ && box.getXSpan() > SectionPos.SECTION_SIZE && chunkX >= SectionPos.blockToSectionCoord(box.minX()) && chunkX <= SectionPos.blockToSectionCoord(box.maxX());
        }
        return centerX == chunkX && box.getZSpan() > SectionPos.SECTION_SIZE && chunkZ >= SectionPos.blockToSectionCoord(box.minZ()) && chunkZ <= SectionPos.blockToSectionCoord(box.maxZ());
    }

    private static boolean alongX(StructurePiece piece) {
        if (piece instanceof PoolElementStructurePiece pool) {
            List<JigsawJunction> junctions = pool.getJunctions();
            if (junctions.size() != 2) return true;
            return junctions.get(0).getSourceX() != junctions.get(1).getSourceX() || junctions.get(0).getSourceZ() == junctions.get(1).getSourceZ();
        }
        if (piece.getOrientation() != null) return piece.getOrientation().getAxis() == Direction.Axis.X;
        return piece.getBoundingBox().getXSpan() >= piece.getBoundingBox().getZSpan();
    }

    private static @Nullable Template template(ServerLevel level, StructurePiece piece) {
        if (!(piece instanceof PoolElementStructurePiece pool)) return null;
        return TEMPLATES.computeIfAbsent(pool.getElement(), element -> encodedTemplate(level, element).map(Template::new)).orElse(null);
    }

    private static Optional<ResourceLocation> encodedTemplate(ServerLevel level, StructurePoolElement element) {
        Tag encoded = StructurePoolElement.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, level.registryAccess()), element).result().orElse(null);
//#if MC >= 26.1
        //$$ if (!(encoded instanceof CompoundTag compound)) {
//#else
        if (!(encoded instanceof CompoundTag compound) || !compound.contains("location", Tag.TAG_STRING)) {
//#endif
            return Optional.empty();
        }
//#if MC >= 26.1
        //$$ return compound.getString("location").map(ResourceLocation::tryParse);
//#else
        return Optional.ofNullable(ResourceLocation.tryParse(compound.getString("location")));
//#endif
    }

    private record Template(ResourceLocation id, List<String> words) {

        private Template(ResourceLocation id) {
            this(id, words(id.getPath()));
        }

        // Only the file name and its folder: folders above name the village kind ("snowy_igloo", "sunflower_plains_farm"), not the piece.
        private static List<String> words(String path) {
            int file = path.lastIndexOf('/');
            int folder = path.lastIndexOf('/', file - 1);
            return List.of(path.substring(folder + 1).split("[/_-]"));
        }
    }
}
