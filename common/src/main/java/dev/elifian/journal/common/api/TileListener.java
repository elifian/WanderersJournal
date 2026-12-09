package dev.elifian.journal.common.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

/** Hears every change of a stored map tile on the server: scans, rescans, imports and overrides. */
@FunctionalInterface
public interface TileListener {

    /**
     * Called on the server thread right after the stored tile of {@code chunk} changed; never called when the new tile equals the old one.
     * {@code previous} is null when the chunk had no stored tile yet; a chunk scanned without a match reports the {@code unknown} tile.
     */
    void changed(ServerLevel level, ChunkPos chunk, @Nullable ResourceLocation previous, ResourceLocation tile);
}
