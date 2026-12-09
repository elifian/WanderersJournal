package dev.elifian.journal.common.client.gui.photo;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.Tween;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class PhotoViewer {

    private static final float OPEN_SECONDS = 0.22f;
    private static final float CLOSE_SECONDS = 0.16f;
    private static final float FILL = 0.82f;
    private static final float MAX_ZOOM = 4.0f;
    private static final float ZOOM_STEP = 1.25f;
    private static final double CLICK_SLOP = 3.0;
    private static final int DIM_ALPHA = 0xB0;
    private static final float ABOVE_JOURNAL = 500.0f;

    private final Tween opening = new Tween();
    private final Tween closing = new Tween();
    private ItemStack photo = ItemStack.EMPTY;
    private Area from = new Area(0, 0, 1, 1);
    private float degrees;
    private float zoom = 1.0f;
    private double panX;
    private double panY;
    private double pressX;
    private double pressY;
    private boolean pressed;
    private boolean moved;
    private int screenWidth = 1;
    private int screenHeight = 1;

    public void open(ItemStack photo, Area from, float degrees) {
        this.photo = photo;
        this.from = from;
        this.degrees = degrees;
        zoom = 1.0f;
        panX = 0.0;
        panY = 0.0;
        pressed = false;
        closing.stop();
        opening.start(OPEN_SECONDS);
        JournalSounds.page();
    }

    public boolean isOpen() {
        return !photo.isEmpty();
    }

    public void render(GuiGraphics graphics, int width, int height) {
        if (!isOpen()) return;
        if (closing.started() && !closing.running()) {
            photo = ItemStack.EMPTY;
            return;
        }
        screenWidth = width;
        screenHeight = height;
        float shown = closing.started() ? 1.0f - closing.value(Tween.Ease.SINE_OUT) : opening.value(Tween.Ease.SINE_OUT);
        int base = base();
        double centerX = Mth.lerp(shown, from.x() + from.width() / 2.0, width / 2.0 + panX);
        double centerY = Mth.lerp(shown, from.y() + from.height() / 2.0, height / 2.0 + panY);
        float scale = Mth.lerp(shown, (float) from.width() / base, zoom);
        graphics.pose().pushPose();
        JournalGui.lift(graphics, ABOVE_JOURNAL);
        graphics.fill(0, 0, width, height, Math.round(DIM_ALPHA * shown) << 24);
        graphics.pose().pushPose();
        JournalGui.translate(graphics, (float) centerX, (float) centerY);
        JournalGui.scale(graphics, scale, scale);
        PhotoArt.loose(graphics, photo, 0.0, 0.0, base, degrees * (1.0f - shown), 1.0f);
        graphics.pose().popPose();
        graphics.pose().popPose();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isOpen()) return false;
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) close();
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return true;
        pressed = true;
        moved = false;
        pressX = mouseX;
        pressY = mouseY;
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY, double dragX, double dragY) {
        if (!isOpen()) return false;
        if (!pressed) return true;
        if (Math.hypot(mouseX - pressX, mouseY - pressY) >= CLICK_SLOP) moved = true;
        if (moved) moveBy(dragX, dragY);
        return true;
    }

    public boolean mouseReleased() {
        if (!isOpen()) return false;
        if (pressed && !moved) close();
        pressed = false;
        return true;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!isOpen()) return false;
        float next = Math.clamp(zoom * (float) Math.pow(ZOOM_STEP, scrollY), 1.0f, MAX_ZOOM);
        double offsetX = mouseX - (screenWidth / 2.0 + panX);
        double offsetY = mouseY - (screenHeight / 2.0 + panY);
        double ratio = next / zoom;
        zoom = next;
        panX = 0.0;
        panY = 0.0;
        moveBy(mouseX - screenWidth / 2.0 - offsetX * ratio, mouseY - screenHeight / 2.0 - offsetY * ratio);
        return true;
    }

    public boolean keyPressed(int keyCode) {
        if (!isOpen()) return false;
        if (keyCode == InputConstants.KEY_ESCAPE) close();
        return true;
    }

    private void close() {
        if (closing.started()) return;
        closing.start(CLOSE_SECONDS);
        JournalSounds.page();
    }

    private int base() {
        return Math.round(Math.min(screenWidth, screenHeight) * FILL);
    }

    private void moveBy(double dx, double dy) {
        double limit = base() * (zoom - 1.0f) / 2.0;
        panX = Math.clamp(panX + dx, -limit, limit);
        panY = Math.clamp(panY + dy, -limit, limit);
    }
}
