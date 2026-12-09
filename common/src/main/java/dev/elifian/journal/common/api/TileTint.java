package dev.elifian.journal.common.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Colours map tiles chunk by chunk, on every map: journal, minimap, scraps and exported images. Client side only. */
public interface TileTint {

    /**
     * The ARGB multiplier for the chunk's tile; {@code 0xFFFFFFFF} leaves it as drawn. Several tints multiply. Called on the render thread
     * only while the tile picture is redrawn, with chunk coordinates in the stored area of a wrapping world.
     */
    int tint(ResourceKey<Level> dimension, int chunkX, int chunkZ, ResourceLocation tile);

    /** Changes whenever {@link #tint} would answer differently; the maps keep their cached tile pictures while every stamp stays the same. */
    default long stamp() {
        return 0L;
    }
}
