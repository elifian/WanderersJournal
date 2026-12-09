package dev.elifian.journal.common.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Describes dimensions whose coordinates wrap around, so a map shows the same tiles on both sides of the seam. */
public interface WorldWrap {

    /** The square area that repeats in the dimension, or null when its coordinates do not wrap. */
    @Nullable Period period(ResourceKey<Level> dimension);

    /** Brings an X coordinate from the continuous client frame into the area the server stores map data in. */
    default double wrapX(ResourceKey<Level> dimension, double x) {
        Period period = period(dimension);
        return period == null ? x : x - period.size() * Math.floor((x - period.minX()) / period.size());
    }

    default double wrapZ(ResourceKey<Level> dimension, double z) {
        Period period = period(dimension);
        return period == null ? z : z - period.size() * Math.floor((z - period.minZ()) / period.size());
    }

    /** The copy of a stored X coordinate that lies nearest to the anchor. */
    default double nearestX(ResourceKey<Level> dimension, double x, double anchorX) {
        Period period = period(dimension);
        return period == null ? x : x + period.size() * Math.rint((anchorX - x) / period.size());
    }

    default double nearestZ(ResourceKey<Level> dimension, double z, double anchorZ) {
        Period period = period(dimension);
        return period == null ? z : z + period.size() * Math.rint((anchorZ - z) / period.size());
    }

    /** The stored area starts at the block coordinates {@code minX}, {@code minZ} and spans {@code size} blocks on both axes; all three are multiples of 16. */
    record Period(int minX, int minZ, int size) {
    }
}
