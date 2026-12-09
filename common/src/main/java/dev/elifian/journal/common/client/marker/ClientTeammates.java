package dev.elifian.journal.common.client.marker;

import dev.elifian.journal.common.network.s2c.TeammateSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.TeammateSyncS2CPacket.Teammate;
import java.util.List;

public final class ClientTeammates {

    private static List<Teammate> teammates = List.of();

    private ClientTeammates() {
    }

    public static void accept(TeammateSyncS2CPacket sync) {
        teammates = sync.teammates();
    }

    public static void clear() {
        teammates = List.of();
    }

    public static List<Teammate> all() {
        return teammates;
    }
}
