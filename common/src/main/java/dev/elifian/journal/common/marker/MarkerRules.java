package dev.elifian.journal.common.marker;

import dev.elifian.journal.common.map.KnowledgeMode;
import dev.elifian.journal.common.map.MapOwners;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.map.ServerMapSettings;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
//#if MC >= 26.1
//$$ import net.minecraft.server.permissions.Permission;
//$$ import net.minecraft.server.permissions.Permissions;
//#endif

public final class MarkerRules {

    public static final int MAX_PINS = 7;

//#if MC >= 26.1
    //$$ private static final Permission OPERATOR_LEVEL = Permissions.COMMANDS_GAMEMASTER;
//#else
    private static final int OPERATOR_LEVEL = 2;
//#endif

    private MarkerRules() {
    }

    /** Team of each player, "" without one; memoized for one pass only. */
    public static Function<UUID, String> teams(MinecraftServer server) {
        return Util.memoize(player -> Objects.requireNonNullElse(MapOwners.teamOf(server, player), ""));
    }

    public static boolean pinLimitReached(Collection<UUID> pins, UUID marker) {
        return pins.size() >= MAX_PINS && !pins.contains(marker);
    }

    public static Component pinLimitText() {
        return Component.translatable("message.wanderers_journal.pin_limit", MAX_PINS);
    }

    public static boolean canSee(Marker marker, UUID viewer, Function<UUID, String> teams) {
        return canSee(marker.owner(), marker.visibility(), marker.journal(), viewer, teams);
    }

    public static boolean canSee(UUID owner, Visibility visibility, Optional<UUID> journal, UUID viewer, Function<UUID, String> teams) {
        return switch (visibility) {
            case PUBLIC -> true;
            case TEAM -> allied(owner, viewer, teams);
            case PRIVATE -> inBook(journal) ? journal.equals(MapServer.book(viewer)) : owner.equals(viewer);
        };
    }

    public static boolean canEdit(Marker marker, ServerPlayer player, Function<UUID, String> teams) {
        return canEdit(marker.owner(), marker.visibility(), marker.journal(), player, teams);
    }

    public static boolean canEdit(UUID owner, Visibility visibility, Optional<UUID> journal, ServerPlayer player, Function<UUID, String> teams) {
        if (!canSee(owner, visibility, journal, player.getUUID(), teams)) return false;
        return owner.equals(player.getUUID()) || visibility == Visibility.PRIVATE || player.hasPermissions(OPERATOR_LEVEL);
    }

    private static boolean inBook(Optional<UUID> journal) {
        return journal.isPresent() && ServerMapSettings.current().knowledge() == KnowledgeMode.JOURNAL;
    }

    public static boolean allied(UUID first, UUID second, Function<UUID, String> teams) {
        if (first.equals(second)) return true;
        String team = teams.apply(first);
        return !team.isEmpty() && team.equals(teams.apply(second));
    }
}
