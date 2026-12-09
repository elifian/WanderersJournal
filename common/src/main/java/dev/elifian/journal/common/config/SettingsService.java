package dev.elifian.journal.common.config;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.album.AlbumService;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.ConfigEditC2SPacket;
import dev.elifian.journal.common.network.s2c.ConfigSyncS2CPacket;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
//#if MC >= 26.1
//$$ import net.minecraft.server.permissions.Permission;
//$$ import net.minecraft.server.permissions.Permissions;
//#endif

public final class SettingsService {

//#if MC >= 26.1
    //$$ private static final Permission EDIT_PERMISSION = Permissions.COMMANDS_OWNER;
//#else
    private static final int EDIT_PERMISSION = 4;
//#endif
    private static final int PERMISSION_CHECK_TICKS = 20;
    private static final ConfigSyncS2CPacket REVOKED = new ConfigSyncS2CPacket(List.of(), false);

    private static final Set<UUID> EDITORS = new HashSet<>();
    private static int revision;
    private static int sentRevision;

    private SettingsService() {
    }

    static void changed() {
        revision++;
    }

    public static void onLogin(ServerPlayer player) {
        sendPublic(player);
        if (canEdit(player) && NetworkProtocol.sendIfPresent(player, snapshot())) EDITORS.add(player.getUUID());
    }

    public static void onLogout(ServerPlayer player) {
        EDITORS.remove(player.getUUID());
    }

    public static void tick(MinecraftServer server) {
        boolean changed = revision != sentRevision;
        if (!changed && server.getTickCount() % PERMISSION_CHECK_TICKS != 0) return;
        sentRevision = revision;
        ConfigSyncS2CPacket snapshot = snapshot();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (changed) sendPublic(player);
            boolean editor = canEdit(player);
            boolean known = EDITORS.contains(player.getUUID());
            if (editor && (changed || !known) && NetworkProtocol.sendIfPresent(player, snapshot)) {
                EDITORS.add(player.getUUID());
            }
            if (!editor && known && NetworkProtocol.sendIfPresent(player, REVOKED)) EDITORS.remove(player.getUUID());
        }
    }

    public static void handle(ServerPlayer player, ConfigEditC2SPacket edit) {
        String name = player.getGameProfile().getName();
        if (!canEdit(player)) {
            WanderersJournal.LOGGER.warn("{} tried to change server settings without permission", name);
            return;
        }
        List<Setting<?>> settings = new ArrayList<>();
        for (SettingValue value : edit.values()) {
            Setting<?> setting = ServerSettings.FILE.setting(value.path());
            if (setting == null || !setting.accepts(value.text())) {
                WanderersJournal.LOGGER.warn("Rejected server settings from {}: {} cannot be {}", name, value.path(), value.text());
                NetworkProtocol.sendIfPresent(player, snapshot());
                return;
            }
            settings.add(setting);
        }
        for (int i = 0; i < settings.size(); i++) {
            Setting<?> setting = settings.get(i);
            SettingValue value = edit.values().get(i);
            String before = setting.text();
            setting.applyText(value.text());
            WanderersJournal.LOGGER.info("{} changed server setting {} from {} to {}", name, value.path(), before, setting.text());
        }
        ServerSettings.FILE.commit();
    }

    private static void sendPublic(ServerPlayer player) {
        JournalModules.send(player);
        AlbumService.sendLimits(player);
    }

    private static boolean canEdit(ServerPlayer player) {
//#if MC >= 26.1
        //$$ return player.permissions().hasPermission(EDIT_PERMISSION) || player.server.isSingleplayerOwner(player.nameAndId());
//#else
        return player.hasPermissions(EDIT_PERMISSION) || player.server.isSingleplayerOwner(player.getGameProfile());
//#endif
    }

    private static ConfigSyncS2CPacket snapshot() {
        List<SettingValue> values = new ArrayList<>();
        for (SettingGroup group : ServerSettings.FILE.groups()) {
            for (Setting<?> setting : group.settings()) {
                values.add(new SettingValue(group.path(setting), setting.text()));
            }
        }
        return new ConfigSyncS2CPacket(values, true);
    }
}
