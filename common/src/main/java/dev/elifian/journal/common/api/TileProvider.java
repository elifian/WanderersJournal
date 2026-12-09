package dev.elifian.journal.common.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jetbrains.annotations.Nullable;

/** Picks the map tile of a scanned chunk from code, for states the data rules cannot express (spreading corruption, mod world events). */
@FunctionalInterface
public interface TileProvider {

    /**
     * Called on the server thread after the data rules chose {@code current}; providers run from the highest priority down and the first
     * non-null answer wins. Return null to keep the tile. Not called for a chunk with a {@link JournalApi#overrideTile} pin.
     */
    @Nullable ResourceLocation tile(ServerLevel level, ChunkAccess chunk, ResourceLocation current);
}
