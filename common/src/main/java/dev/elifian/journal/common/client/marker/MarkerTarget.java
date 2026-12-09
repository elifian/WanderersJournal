package dev.elifian.journal.common.client.marker;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.WorldWrap;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.WorldJsonStore;
import dev.elifian.journal.common.client.gui.JournalToast;
import dev.elifian.journal.common.client.gui.MarkerText;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.notice.JournalNotice;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class MarkerTarget {

    private static final WorldJsonStore STORE = new WorldJsonStore("wanderers_journal_target.json", "the marker targets");

    private static @Nullable String world;
    private static @Nullable UUID target;
    private static int shownDistance = -1;
    private static String distanceText = "";

    private MarkerTarget() {
    }

    public static boolean is(UUID marker) {
        return marker.equals(target);
    }

    public static @Nullable Marker marker() {
        return target == null || !ClientModules.enabled(JournalModule.TARGET) ? null : ClientMarkers.get(target);
    }

    public static @Nullable Marker in(ResourceKey<Level> dimension) {
        Marker marker = marker();
        return marker != null && marker.dim().equals(dimension) ? marker : null;
    }

    public static void toggle(Marker marker) {
        set(is(marker.id()) ? null : marker.id());
    }

    public static Component toggleText(Marker marker, ResourceKey<Level> here) {
        String key = is(marker.id()) ? "markers.target.stop" : marker.dim().equals(here) ? "markers.target" : "markers.target.other";
        return WanderersJournal.text(key, MarkerText.dimension(marker.dim()));
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        Marker marker = in(player.level().dimension());
        double arrive = MarkerClientSettings.targetArriveDistance;
        if (marker == null || distanceSquared(player, marker) > arrive * arrive) return;
        set(null);
        JournalToast.notice(JournalNotice.Kind.TARGET, MarkerText.name(marker));
    }

    public static double distanceSquared(LocalPlayer player, Marker marker) {
        return Mth.lengthSquared(offsetX(player, marker), offsetZ(player, marker));
    }

    static double offsetX(LocalPlayer player, Marker marker) {
        WorldWrap wrap = JournalApi.worldWrap();
        return wrap.nearestX(marker.dim(), marker.x() + 0.5, player.getX()) - player.getX();
    }

    static double offsetZ(LocalPlayer player, Marker marker) {
        WorldWrap wrap = JournalApi.worldWrap();
        return wrap.nearestZ(marker.dim(), marker.z() + 0.5, player.getZ()) - player.getZ();
    }

    public static String distanceText(LocalPlayer player, Marker marker) {
        int blocks = (int) Math.sqrt(distanceSquared(player, marker));
        if (blocks != shownDistance) {
            shownDistance = blocks;
            distanceText = I18n.get("journal.wanderers_journal.target.distance", blocks);
        }
        return distanceText;
    }

    static void synced(boolean replace, List<UUID> removed) {
        if (world == null) load();
        if (target != null && (removed.contains(target) || replace && !ClientMarkers.known(target))) set(null);
    }

    static void forget() {
        world = null;
        target = null;
    }

    private static void load() {
        world = WorldJsonStore.world();
        JsonElement saved = STORE.stored(UnaryOperator.identity());
        try {
            target = saved == null ? null : UUID.fromString(saved.getAsString());
        } catch (RuntimeException exception) {
            WanderersJournal.LOGGER.warn("Ignoring the unreadable marker target of {}", world, exception);
            target = null;
        }
    }

    private static void set(@Nullable UUID marker) {
        target = marker;
        JsonObject loaded = STORE.entries();
        String legacy = WorldJsonStore.legacyWorld();
        if (legacy != null) loaded.remove(legacy);
        if (marker == null) loaded.remove(world);
        else loaded.addProperty(world, marker.toString());
        STORE.save();
    }
}
