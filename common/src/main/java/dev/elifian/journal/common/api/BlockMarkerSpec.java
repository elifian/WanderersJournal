package dev.elifian.journal.common.api;

import dev.elifian.journal.common.marker.Visibility;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** The marker a block gets. A null visibility takes {@code markers.defaultVisibility} for a player owner and public for the server; {@code ownedByPlacer} falls back to the server when no player placed the block. */
public record BlockMarkerSpec(ResourceLocation type, String label, @Nullable Visibility visibility, boolean ownedByPlacer) {
}
