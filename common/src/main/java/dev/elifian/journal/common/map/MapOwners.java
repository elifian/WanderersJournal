package dev.elifian.journal.common.map;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.TeamProvider;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.server.players.NameAndId;
//#endif
//#if MC < 26.1
import com.mojang.authlib.GameProfile;
//#endif

public final class MapOwners {

    static final String SERVER = "server";
    private static final String JOURNAL_PREFIX = "journal:";
    static final String TEAM_PREFIX = "team:";

    public enum Kind {
        PLAYER,
        TEAM,
        SERVER
    }

    private MapOwners() {
    }

    static String personal(UUID player) {
        return "player:" + player;
    }

    static Kind kind(String owner) {
        if (owner.equals(SERVER)) return Kind.SERVER;
        return owner.startsWith(TEAM_PREFIX) ? Kind.TEAM : Kind.PLAYER;
    }

    static @Nullable String of(MinecraftServer server, ServerPlayer player, @Nullable UUID book) {
        return switch (ServerMapSettings.current().knowledge()) {
            case SERVER -> SERVER;
            case PLAYER -> personal(player.getUUID());
            case TEAM -> team(server, player);
            case JOURNAL -> book == null ? null : JOURNAL_PREFIX + book;
        };
    }

    public static @Nullable String keeper(ServerPlayer player) {
        if (ServerMapSettings.current().knowledge() != KnowledgeMode.JOURNAL) return personal(player.getUUID());
        return MapServer.book(player.getUUID()).map(book -> JOURNAL_PREFIX + book).orElse(null);
    }

    public static @Nullable String teamOf(MinecraftServer server, UUID player) {
        for (TeamProvider provider : JournalApi.teamProviders()) {
            String team = provider.team(server, player);
            if (team != null) return TEAM_PREFIX + team;
        }
        ServerPlayer online = server.getPlayerList().getPlayer(player);
//#if MC >= 26.1
        //$$ String name = online != null ? online.getScoreboardName() : server.services().nameToIdCache().get(player).map(NameAndId::name).orElse(null);
//#else
        String name = online != null ? online.getScoreboardName() : server.getProfileCache().get(player).map(GameProfile::getName).orElse(null);
//#endif
        PlayerTeam scoreboard = name == null ? null : server.getScoreboard().getPlayersTeam(name);
        return scoreboard == null ? null : TEAM_PREFIX + "scoreboard." + scoreboard.getName();
    }

    public static boolean sameTeam(MinecraftServer server, UUID first, UUID second) {
        String team = teamOf(server, first);
        return team != null && team.equals(teamOf(server, second));
    }

    private static String team(MinecraftServer server, ServerPlayer player) {
        String team = teamOf(server, player.getUUID());
        return team != null ? team : personal(player.getUUID());
    }
}
