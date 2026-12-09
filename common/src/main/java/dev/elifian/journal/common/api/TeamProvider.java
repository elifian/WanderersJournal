package dev.elifian.journal.common.api;

import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/** Tells which team shares a journal with a player when map knowledge is shared per team. */
@FunctionalInterface
public interface TeamProvider {

    /** A stable team id, or null when this provider puts the player in no team. Called on the server thread. */
    @Nullable String team(MinecraftServer server, UUID player);
}
