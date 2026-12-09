package dev.elifian.journal.common.client.marker;

import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerInk;
import dev.elifian.journal.common.marker.MarkerRules;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.network.c2s.MarkerRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.PinMarkerC2SPacket;
import dev.elifian.journal.common.network.s2c.MarkerSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.PinSyncS2CPacket;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.server.permissions.Permission;
//$$ import net.minecraft.server.permissions.Permissions;
//#endif

public final class ClientMarkers {

//#if MC >= 26.1
    //$$ private static final Permission OPERATOR_LEVEL = Permissions.COMMANDS_GAMEMASTER;
//#else
    private static final int OPERATOR_LEVEL = 2;
//#endif
    private static final int STALE = -1;
    private static final Map<UUID, Marker> MARKERS = new LinkedHashMap<>();
    private static final List<Marker> SHOWN = new ArrayList<>();
    private static final Collection<Marker> SHOWN_VIEW = Collections.unmodifiableList(SHOWN);
    private static int shownModules = STALE;
    private static List<UUID> pins = List.of();
    private static Visibility defaultVisibility = Visibility.PRIVATE;
    private static MarkerInk ink = MarkerInk.NONE;
    private static boolean hidden;
    private static int changes;

    private ClientMarkers() {
    }

    public static void accept(MarkerSyncS2CPacket sync) {
        if (sync.replace()) MARKERS.clear();
        defaultVisibility = sync.defaultVisibility();
        ink = sync.ink();
        for (UUID id : sync.removed()) MARKERS.remove(id);
        for (Marker marker : sync.upserts()) MARKERS.put(marker.id(), marker);
        shownModules = STALE;
        changes++;
        MarkerTarget.synced(sync.replace(), sync.removed());
    }

    public static void accept(PinSyncS2CPacket sync) {
        pins = sync.pins();
    }

    public static List<Marker> pinned() {
        List<Marker> pinned = new ArrayList<>();
        for (UUID id : pins) {
            Marker marker = get(id);
            if (marker != null) pinned.add(marker);
        }
        return pinned;
    }

    public static boolean isPinned(UUID marker) {
        return pins.contains(marker);
    }

    public static boolean pinsFull() {
        int count = 0;
        for (UUID id : pins) if (MARKERS.containsKey(id)) count++;
        return count >= MarkerRules.MAX_PINS;
    }

    public static void setPinned(UUID marker, boolean pinned) {
        ServerJournal.send(new PinMarkerC2SPacket(marker, pinned));
    }

    public static void clear() {
        pins = List.of();
        MARKERS.clear();
        shownModules = STALE;
        changes++;
        defaultVisibility = Visibility.PRIVATE;
        hidden = false;
        ink = MarkerInk.NONE;
        MarkerTarget.forget();
    }

    public static Collection<Marker> all() {
        if (shownModules == ClientModules.changes()) return SHOWN_VIEW;
        shownModules = ClientModules.changes();
        SHOWN.clear();
        for (Marker marker : MARKERS.values()) if (shown(marker)) SHOWN.add(marker);
        return SHOWN_VIEW;
    }

    /** Returns a counter that grows whenever the synced markers change. */
    public static int changes() {
        return changes;
    }

    public static @Nullable Marker get(UUID id) {
        Marker marker = MARKERS.get(id);
        return marker != null && shown(marker) ? marker : null;
    }

    public static boolean shown(Marker marker) {
        return ClientModules.enabled(marker.module());
    }

    static boolean known(UUID id) {
        return MARKERS.containsKey(id);
    }

    public static Visibility defaultVisibility() {
        return defaultVisibility;
    }

    public static MarkerInk ink() {
        return ink;
    }

    public static boolean hidden() {
        return hidden;
    }

    public static void toggleHidden() {
        hidden = !hidden;
    }

    public static boolean editable(Marker marker) {
        LocalPlayer player = Minecraft.getInstance().player;
        return marker.owner().equals(player.getUUID()) || marker.visibility() == Visibility.PRIVATE || player.hasPermissions(OPERATOR_LEVEL);
    }

    public static void save(Marker marker) {
        ServerJournal.send(new MarkerRequestC2SPacket(marker, false));
    }

    public static void delete(Marker marker) {
        ServerJournal.send(new MarkerRequestC2SPacket(marker, true));
    }
}
