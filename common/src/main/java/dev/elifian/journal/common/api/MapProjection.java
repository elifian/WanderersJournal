package dev.elifian.journal.common.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Maps world block coordinates to the screen area a map is drawn in; the same projection serves the journal, the minimap, scrap pictures and exported images. */
public interface MapProjection {

    /** The dimension the map shows. */
    ResourceKey<Level> dimension();

    /** Screen pixels per block; continuous, changes while zooming. */
    double scale();

    /** Screen X in pixels of a world X in blocks, without wrap correction; {@link #screenXNearest} handles wrapping worlds. */
    double screenX(double worldX);

    /** Screen Y in pixels of a world Z in blocks. */
    double screenY(double worldZ);

    /** Screen position of a stored world coordinate, using the copy nearest to the middle of the drawn area in worlds that wrap. */
    default double screenXNearest(double worldX) {
        return screenX(JournalApi.worldWrap().nearestX(dimension(), worldX, worldX(left() + width() / 2.0)));
    }

    default double screenYNearest(double worldZ) {
        return screenY(JournalApi.worldWrap().nearestZ(dimension(), worldZ, worldZ(top() + height() / 2.0)));
    }

    /** World X in blocks under a screen X in pixels. */
    double worldX(double screenX);

    /** World Z in blocks under a screen Y in pixels. */
    double worldZ(double screenY);

    /** The drawn area in screen pixels; overlays clip to it. */
    int left();

    int top();

    int width();

    int height();

    /** True for the minimap and scrap pictures, where overlays draw smaller and skip labels. */
    boolean compact();

    /** Which picture is being drawn; overlays showing live state can skip {@link MapKind#SCRAP}, whose picture is cached. */
    MapKind kind();
}
