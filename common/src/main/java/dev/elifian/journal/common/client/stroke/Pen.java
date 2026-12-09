package dev.elifian.journal.common.client.stroke;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.api.WorldWrap;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalToast;
import dev.elifian.journal.common.client.marker.ClientMarkers;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.item.ink.JournalInk;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.notice.JournalNotice;
import dev.elifian.journal.common.stroke.Stroke;
import dev.elifian.journal.common.stroke.StrokeService;
import dev.elifian.journal.common.stroke.StrokeStyle;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class Pen {

    private static final double MIN_SPACING = 2.0;
    private static final long PENDING_MILLIS = 1500L;

    private static boolean active;
    private static boolean straight;
    private static @Nullable Look penLook;
    private static @Nullable Stroke selected;
    private static @Nullable Look editLook;
    private static @Nullable ResourceKey<Level> drawingIn;
    private static final IntArrayList POINTS_X = new IntArrayList();
    private static final IntArrayList POINTS_Z = new IntArrayList();
    private static double lastScreenX;
    private static double lastScreenY;
    private static int cursorX;
    private static int cursorZ;
    private static double length;
    private static double budget;
    private static @Nullable Stroke pending;
    private static long pendingUntil;
    private static boolean erasing;
    private static boolean scrubbing;
    private static final Set<UUID> ERASED = new HashSet<>();

    private Pen() {
    }

    public static boolean active() {
        return active;
    }

    public static void toggle() {
        JournalSounds.toggle();
        active = !active;
        erasing = false;
        drawingIn = null;
        selected = null;
    }

    public static void stop() {
        active = false;
        erasing = false;
        drawingIn = null;
    }

    public static boolean straight() {
        return straight;
    }

    public static void toggleStraight() {
        JournalSounds.toggle();
        straight = !straight;
    }

    public static boolean erasing() {
        return erasing;
    }

    public static void toggleErasing() {
        JournalSounds.toggle();
        erasing = !erasing;
        drawingIn = null;
    }

    public static void startErasing(MapProjection projection, double mouseX, double mouseY) {
        scrubbing = true;
        erase(projection, mouseX, mouseY);
    }

    public static boolean erase(MapProjection projection, double mouseX, double mouseY) {
        if (!scrubbing) return false;
        Stroke stroke = StrokeOverlay.strokeAt(projection, mouseX, mouseY);
        if (stroke == null || !ClientStrokes.editable(stroke) || !ERASED.add(stroke.id())) return true;
        JournalSounds.delete();
        ClientStrokes.delete(stroke);
        return true;
    }

    public static boolean stopErasing() {
        boolean was = scrubbing;
        scrubbing = false;
        ERASED.clear();
        return was;
    }

    public static Look look() {
        if (selected != null) return editLook;
        if (penLook == null) {
            penLook = new Look(PenPalette.defaultRgb(), Stroke.MIN_WIDTH, StrokeStyle.SOLID.id(), ClientMarkers.defaultVisibility());
        }
        return penLook;
    }

    public static void setLook(Look look) {
        if (selected != null) editLook = look;
        else penLook = look;
    }

    public static void select(Stroke stroke) {
        JournalSounds.select();
        active = false;
        drawingIn = null;
        selected = stroke;
        editLook = Look.of(stroke);
    }

    public static @Nullable Stroke editing() {
        if (selected != null && !ClientStrokes.has(selected.id())) selected = null;
        return selected == null ? null : selected.with(editLook.rgb(), editLook.width(), editLook.style(), editLook.visibility());
    }

    public static void cancelEdit() {
        JournalSounds.cancel();
        selected = null;
    }

    public static void confirmEdit() {
        Stroke edited = editing();
        if (edited == null) return;
        if (edited.rgb() != selected.rgb() && !inked(edited.rgb(), StrokeService.cost(edited))) return;
        JournalSounds.save();
        ClientStrokes.save(edited);
        selected = null;
    }

    public static void deleteSelected() {
        if (selected == null) return;
        JournalSounds.delete();
        ClientStrokes.delete(selected);
        selected = null;
    }

    public static void undo(ResourceKey<Level> dimension) {
        Stroke last = ClientStrokes.lastOwn(dimension);
        if (last == null) return;
        JournalSounds.delete();
        ClientStrokes.delete(last);
    }

    public static boolean panning() {
//#if MC >= 26.3
        //$$ return InputConstants.isKeyDown(InputConstants.KEY_SPACE);
//#else
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), InputConstants.KEY_SPACE);
//#endif
    }

    public static void begin(MapProjection projection, double mouseX, double mouseY) {
        drawingIn = projection.dimension();
        POINTS_X.clear();
        POINTS_Z.clear();
        length = 0.0;
        budget = inkBudget();
        cursorX = Mth.floor(projection.worldX(mouseX));
        cursorZ = Mth.floor(projection.worldZ(mouseY));
        POINTS_X.add(cursorX);
        POINTS_Z.add(cursorZ);
        lastScreenX = mouseX;
        lastScreenY = mouseY;
    }

    public static boolean extend(MapProjection projection, double mouseX, double mouseY) {
        if (drawingIn == null) return false;
        cursorX = Mth.floor(projection.worldX(mouseX));
        cursorZ = Mth.floor(projection.worldZ(mouseY));
        if (Math.hypot(mouseX - lastScreenX, mouseY - lastScreenY) < MIN_SPACING || POINTS_X.size() >= Stroke.MAX_POINTS) {
            return true;
        }
        int previousX = POINTS_X.getInt(POINTS_X.size() - 1);
        int previousZ = POINTS_Z.getInt(POINTS_Z.size() - 1);
        double step = Math.hypot(cursorX - previousX, cursorZ - previousZ);
        if (step == 0.0 || length + step > Math.min(budget, Stroke.MAX_LENGTH_BLOCKS)) return true;
        POINTS_X.add(cursorX);
        POINTS_Z.add(cursorZ);
        length += step;
        lastScreenX = mouseX;
        lastScreenY = mouseY;
        return true;
    }

    public static boolean finish() {
        Stroke stroke = drawing();
        if (stroke == null) return false;
        drawingIn = null;
        WorldWrap wrap = JournalApi.worldWrap();
        int shiftX = Mth.floor(wrap.wrapX(stroke.dim(), stroke.x()[0] + 0.5)) - stroke.x()[0];
        int shiftZ = Mth.floor(wrap.wrapZ(stroke.dim(), stroke.z()[0] + 0.5)) - stroke.z()[0];
        int[] x = stroke.x().clone();
        int[] z = stroke.z().clone();
        for (int i = 0; i < x.length; i++) {
            x[i] += shiftX;
            z[i] += shiftZ;
        }
        Stroke drawn = new Stroke(UUID.randomUUID(), stroke.owner(), stroke.visibility(), stroke.dim(), stroke.rgb(), stroke.width(), stroke.style(), x, z, Optional.empty()).simplified();
        if (!inked(drawn.rgb(), StrokeService.cost(drawn))) return true;
        JournalSounds.place();
        ClientStrokes.save(drawn);
        pending = drawn;
        pendingUntil = Util.getMillis() + PENDING_MILLIS;
        return true;
    }

    public static @Nullable Stroke drawing() {
        if (drawingIn == null) return null;
        Look look = look();
        UUID owner = Minecraft.getInstance().player.getUUID();
        boolean line = straight || Screen.hasShiftDown() || POINTS_X.size() == 1;
        int startX = POINTS_X.getInt(0);
        int startZ = POINTS_Z.getInt(0);
        double reach = Math.hypot(cursorX - startX, cursorZ - startZ);
        double scale = reach > budget ? budget / reach : 1.0;
        int[] x = line ? new int[] {startX, startX + (int) ((cursorX - startX) * scale)} : POINTS_X.toIntArray();
        int[] z = line ? new int[] {startZ, startZ + (int) ((cursorZ - startZ) * scale)} : POINTS_Z.toIntArray();
        return new Stroke(Util.NIL_UUID, owner, look.visibility(), drawingIn, look.rgb(), look.width(), look.style(), x, z, Optional.empty());
    }

    private static double inkBudget() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (JournalInk.free(player)) return Double.MAX_VALUE;
        ItemStack journal = JournalItems.find(player);
        return journal.isEmpty() ? 0.0 : JournalInk.remaining(journal, look().rgb());
    }

    public static @Nullable Stroke pending() {
        if (pending != null && (ClientStrokes.has(pending.id()) || Util.getMillis() > pendingUntil)) pending = null;
        return pending;
    }

    public static boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (PenToolbar.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (keyCode != InputConstants.KEY_ESCAPE) return false;
        if (drawingIn != null) {
            drawingIn = null;
            return true;
        }
        if (selected != null) {
            cancelEdit();
            return true;
        }
        if (!active) return false;
        toggle();
        return true;
    }

    public static void close() {
        drawingIn = null;
        selected = null;
    }

    public static void reset() {
        close();
        active = false;
        erasing = false;
        pending = null;
    }

    public static boolean inked(int rgb, int cost) {
        if (cost == 0) return true;
        LocalPlayer player = Minecraft.getInstance().player;
        Component problem = JournalInk.shortage(player, JournalItems.find(player), rgb, cost);
        if (problem == null) return true;
        JournalToast.notice(JournalNotice.Kind.INK, problem);
        return false;
    }

    public record Look(int rgb, int width, ResourceLocation style, Visibility visibility) {

        static Look of(Stroke stroke) {
            return new Look(stroke.rgb(), stroke.width(), stroke.style(), stroke.visibility());
        }

        public Look withRgb(int value) {
            return new Look(value & 0xFFFFFF, width, style, visibility);
        }

        public Look nextWidth() {
            return new Look(rgb, width % Stroke.MAX_WIDTH + 1, style, visibility);
        }

        public Look nextStyle() {
            return new Look(rgb, width, ClientStrokeStyles.next(style), visibility);
        }

        public Look nextVisibility() {
            return new Look(rgb, width, style, visibility.next());
        }
    }
}
