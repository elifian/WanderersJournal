package dev.elifian.journal.common.client.marker;

import dev.elifian.journal.common.marker.Marker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class LocatorBarMarkers {

    private LocatorBarMarkers() {
    }

    public static void draw(GuiGraphics graphics, LocalPlayer player, float yaw, float halfViewAngle, float centerX, float halfWidth, int top, int markerSize) {
        if (!MarkerClientSettings.locatorBar) return;
        for (Marker marker : ClientMarkers.all()) {
            if (!inRange(player, marker)) continue;
            double dx = MarkerTarget.offsetX(player, marker);
            double dz = MarkerTarget.offsetZ(player, marker);
            float relative = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
            if (Math.abs(relative) > halfViewAngle) continue;
            int x = Mth.floor(centerX + relative / halfViewAngle * halfWidth);
            MarkerArt.outlinedIcon(graphics, MarkerTypes.get(marker.type()).icon(), marker.color(), x - markerSize / 2, top, markerSize);
        }
    }

    public static boolean any(LocalPlayer player) {
        if (!MarkerClientSettings.locatorBar) return false;
        for (Marker marker : ClientMarkers.all()) {
            if (inRange(player, marker)) return true;
        }
        return false;
    }

    private static boolean inRange(LocalPlayer player, Marker marker) {
        if (!marker.dim().equals(player.level().dimension()) || MarkerTypes.get(marker.type()).text()) return false;
        double dx = MarkerTarget.offsetX(player, marker);
        double dz = MarkerTarget.offsetZ(player, marker);
        return dx * dx + dz * dz <= MarkerClientSettings.locatorRange * MarkerClientSettings.locatorRange;
    }
}
