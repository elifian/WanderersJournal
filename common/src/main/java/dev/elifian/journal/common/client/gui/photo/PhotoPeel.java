package dev.elifian.journal.common.client.gui.photo;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalScreen;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.Tween;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryTip;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class PhotoPeel {

    public static final int SIZE = 82;

    private static final double PULL_OFF = 40.0;
    private static final double CLICK_SLOP = 2.0;
    private static final float SWING = 0.15f;
    private static final float MAX_SWING = 10.0f;
    private static final float SLIDE_BACK_SECONDS = 0.18f;
    private static final float TUCK_IN_SECONDS = 0.3f;
    private static final int[] TILTS = {-4, -3, -2, 2, 3, 4};
    private static final Component PULL = WanderersJournal.text("photos.pull");
    private static final Component RELEASE = WanderersJournal.text("photos.release");

    private final Tween slide = new Tween();
    private @Nullable ResourceLocation held;
    private ItemStack heldPhoto = ItemStack.EMPTY;
    private Area heldFrame = Area.EMPTY;
    private @Nullable ResourceLocation sliding;
    private double grabX;
    private double grabY;
    private double offsetX;
    private double offsetY;
    private double slideX;
    private double slideY;
    private @Nullable Lifted lifted;

    private record Lifted(ItemStack photo, double x, double y, float degrees) {
    }

    public static float tilt(ResourceLocation key) {
        return TILTS[Math.floorMod(key.hashCode(), TILTS.length)];
    }

    public static Area resting(Area frame) {
        return new Area(frame.x() + (frame.width() - SIZE) / 2, frame.y() + (frame.height() - SIZE) / 2, SIZE, SIZE);
    }

    private static boolean over(Area frame, ResourceLocation key, double ax, double ay) {
        double radians = Math.toRadians(-tilt(key));
        double dx = ax - (frame.x() + frame.width() / 2.0);
        double dy = ay - (frame.y() + frame.height() / 2.0);
        double localX = dx * Math.cos(radians) - dy * Math.sin(radians);
        double localY = dx * Math.sin(radians) + dy * Math.cos(radians);
        return Math.abs(localX) <= SIZE / 2.0 && Math.abs(localY) <= SIZE / 2.0;
    }

    public boolean press(Area frame, ResourceLocation key, ItemStack photo, double ax, double ay) {
        if (!over(frame, key, ax, ay)) return false;
        held = key;
        heldPhoto = photo;
        heldFrame = frame;
        sliding = null;
        grabX = ax;
        grabY = ay;
        offsetX = 0.0;
        offsetY = 0.0;
        return true;
    }

    public boolean drag(double ax, double ay) {
        if (held == null) return false;
        offsetX = ax - grabX;
        offsetY = ay - grabY;
        return true;
    }

    public boolean release(Consumer<ResourceLocation> takeOut) {
        if (held == null) return false;
        double pulled = Math.hypot(offsetX, offsetY);
        if (pulled >= PULL_OFF) {
            JournalSounds.page();
            takeOut.accept(held);
        } else if (pulled < CLICK_SLOP) {
            JournalScreen.viewPhoto(heldPhoto, JournalGui.layout().toScreen(resting(heldFrame)), tilt(held));
        } else {
            slideFrom(held, offsetX, offsetY, SLIDE_BACK_SECONDS);
        }
        held = null;
        heldPhoto = ItemStack.EMPTY;
        return true;
    }

    public void tuckIn(ResourceLocation key, double fromX, double fromY) {
        slideFrom(key, fromX, fromY, TUCK_IN_SECONDS);
    }

    public void render(GuiGraphics graphics, Area frame, ItemStack photo, ResourceLocation key, int ax, int ay, BestiaryTip tip) {
        float degrees = tilt(key);
        double x = 0.0;
        double y = 0.0;
        float lift = 0.0f;
        if (key.equals(held)) {
            x = offsetX;
            y = offsetY;
            lift = 1.0f;
            if (pulledOff()) tip.show(RELEASE);
        } else if (key.equals(sliding) && slide.running()) {
            lift = 1.0f - slide.value(Tween.Ease.SINE_OUT);
            x = slideX * lift;
            y = slideY * lift;
        } else if (held == null && JournalGui.controls().region(graphics, resting(frame)) && over(frame, key, ax, ay)) {
            tip.show(PULL);
        }
        float swing = Math.clamp((float) x * SWING, -MAX_SWING, MAX_SWING);
        double centerX = frame.x() + frame.width() / 2.0 + x;
        double centerY = frame.y() + frame.height() / 2.0 + y;
        if (key.equals(held)) lifted = new Lifted(photo, centerX, centerY, degrees + swing);
        else PhotoArt.loose(graphics, photo, centerX, centerY, SIZE, degrees + swing, lift);
        PhotoArt.corners(graphics, frame, SIZE, degrees);
    }

    public void renderLifted(GuiGraphics graphics) {
        if (lifted == null) return;
        PhotoArt.loose(graphics, lifted.photo(), lifted.x(), lifted.y(), SIZE, lifted.degrees(), 1.0f);
        lifted = null;
    }

    private boolean pulledOff() {
        return Math.hypot(offsetX, offsetY) >= PULL_OFF;
    }

    private void slideFrom(ResourceLocation key, double fromX, double fromY, float seconds) {
        sliding = key;
        slideX = fromX;
        slideY = fromY;
        slide.start(seconds);
    }
}
