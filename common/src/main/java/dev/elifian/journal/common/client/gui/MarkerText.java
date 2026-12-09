package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.marker.MarkerTypes;
import dev.elifian.journal.common.marker.Marker;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.Level;

public final class MarkerText {

    private static final int SHORT_DESCRIPTION = 80;

    private MarkerText() {
    }

    public static Component name(Marker marker) {
        return marker.label().isEmpty() ? MarkerTypes.get(marker.type()).name() : Component.literal(marker.shownLabel());
    }

    public static String shortDescription(Marker marker) {
        return StringUtil.truncateStringIfNecessary(marker.description().replaceAll("\\s+", " "), SHORT_DESCRIPTION, true);
    }

    public static Component dimension(ResourceKey<Level> dimension) {
        ResourceLocation id = dimension.location();
        String key = "journal.wanderers_journal.dimension." + id.getNamespace() + "." + id.getPath();
        return Language.getInstance().has(key) ? Component.translatable(key) : Component.literal(id.getPath());
    }

    public static Component owner(Marker marker) {
        return owner(marker.owner());
    }

    public static Component owner(UUID owner) {
        if (owner.equals(Marker.SERVER_OWNER)) return WanderersJournal.text("markers.owner.server");
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        PlayerInfo info = connection == null ? null : connection.getPlayerInfo(owner);
        return info == null ? WanderersJournal.text("markers.owner.unknown") : Component.literal(info.getProfile().getName());
    }
}
