package dev.elifian.journal.common.api;

import dev.elifian.journal.common.map.MapOwners;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Tells whose explored map reaches a player as hearsay: places a sharing player explored show faded on the other's map until they go there. */
@FunctionalInterface
public interface MapSharing {

    /** Players in one team by the registered {@link TeamProvider}s or the scoreboard; used while no other rule is registered. */
    MapSharing TEAMMATES = (server, from, to) -> MapOwners.sameTeam(server, from, to.getUUID());

    /** Whether what {@code from} explored reaches {@code to}. Called on the server thread, also for offline {@code from} players. */
    boolean shares(MinecraftServer server, UUID from, ServerPlayer to);
}
