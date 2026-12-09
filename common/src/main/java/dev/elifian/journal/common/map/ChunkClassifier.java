package dev.elifian.journal.common.map;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.map.rules.MapRules;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class ChunkClassifier {

    private static final int NETHER_SEA_LEVEL = 32;
    private static final int FLAT_SEA_LEVEL = -63;
    // Bound by the client: the flag lives in a client-only class the server must not load.
    private static Predicate<Level> flatWorld = level -> false;

    private ChunkClassifier() {
    }

    static @Nullable ResourceLocation classify(ServerLevel level, LevelChunk chunk) {
        ResourceLocation override = TileOverrides.get(level).tile(chunk.getPos());
        if (override != null) return override;
        MapRules rules = MapRules.current();
        ResourceLocation tile = terrain(level, chunk, rules, seaLevel(level));
        ResourceLocation structure = StructureTiles.match(level, chunk, rules);
        if (structure != null) tile = structure;
        ResourceLocation current = tile == null ? DimensionPalette.UNKNOWN : tile;
        for (JournalApi.RegisteredTileProvider registered : JournalApi.tileProviders()) {
            ResourceLocation provided = registered.provider().tile(level, chunk, current);
            if (provided != null) return provided;
        }
        return tile;
    }

    public static @Nullable ResourceLocation terrain(Level level, LevelChunk chunk, MapRules rules, int seaLevel) {
        ResourceLocation triggered = TriggerScan.match(chunk, rules);
        return triggered == null ? SurfaceScan.scan(level, chunk, rules, seaLevel) : triggered;
    }

    public static void bindFlatWorld(Predicate<Level> flat) {
        flatWorld = flat;
    }

    public static int seaLevel(Level level) {
        if (level instanceof ServerLevel server) return server.getChunkSource().getGenerator().getSeaLevel();
        if (level.dimensionType().hasCeiling()) return NETHER_SEA_LEVEL;
        return flatWorld.test(level) ? FLAT_SEA_LEVEL : level.getSeaLevel();
    }
}
