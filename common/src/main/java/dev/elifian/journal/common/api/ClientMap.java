package dev.elifian.journal.common.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** What the local player's map shows, as synced from the server. Client thread only; chunk coordinates wrap like {@link WorldWrap}. */
public interface ClientMap {

    /** The tile the map shows at the chunk, or null when it shows none; tiles known only by hearsay count only while the hearsay module is on. */
    @Nullable ResourceLocation tile(ResourceKey<Level> dimension, int chunkX, int chunkZ);

    /** Whether the player's own map, or their team's, has explored the chunk. */
    boolean known(ResourceKey<Level> dimension, int chunkX, int chunkZ);

    /** Whether the chunk is shown only from maps the player heard of; always false while the hearsay module is off. */
    boolean heard(ResourceKey<Level> dimension, int chunkX, int chunkZ);

    /** A counter that grows whenever any tile, palette or region the map holds changes; compare it to skip work when nothing changed. */
    long revision();
}
