package dev.elifian.journal.common.client.gui.photo;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalSprites;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class PhotoArt {

    private static final int SHADOW_SIZE = 8;
    private static final int SHADOW_LIFT = 3;
    private static final int CORNER = 7;
    private static final int CORNER_OVERHANG = 1;
    private static final float ABOVE_PHOTO = 5.0f;
    private static final float LIFTED = 150.0f;
    private static final ResourceLocation SHADOW = WanderersJournal.id("textures/gui/journal/bestiary/photo_shadow.png");
    private static final ResourceLocation CORNERS = WanderersJournal.id("textures/gui/journal/bestiary/photo_corners.png");

    private PhotoArt() {
    }

    public static void photo(GuiGraphics graphics, ItemStack stack, int x, int y, int size) {
        JournalApi.photoSource(stack).ifPresent(source -> source.render(graphics, stack, x, y, size));
    }

    public static void loose(GuiGraphics graphics, ItemStack stack, double centerX, double centerY, int size, float degrees, float lift) {
        graphics.pose().pushPose();
        JournalGui.lift(graphics, lift > 0.0f ? LIFTED : 0.0f);
        JournalGui.translate(graphics, (float) centerX, (float) centerY);
        JournalGui.rotate(graphics, degrees);
        JournalGui.translate(graphics, -size / 2.0f, -size / 2.0f);
        int shadow = 1 + Math.round(lift * SHADOW_LIFT);
        JournalSprites.blit(graphics, SHADOW, shadow, shadow, size, size, SHADOW_SIZE, SHADOW_SIZE);
        photo(graphics, stack, 0, 0, size);
        graphics.pose().popPose();
    }

    public static void corners(GuiGraphics graphics, Area slot, int size, float degrees) {
        graphics.pose().pushPose();
        JournalGui.lift(graphics, ABOVE_PHOTO);
        JournalGui.translate(graphics, slot.x() + slot.width() / 2.0f, slot.y() + slot.height() / 2.0f);
        JournalGui.rotate(graphics, degrees);
        JournalGui.translate(graphics, -size / 2.0f, -size / 2.0f);
        int far = size - CORNER + CORNER_OVERHANG;
        int near = -CORNER_OVERHANG;
        JournalSprites.art(graphics, CORNERS, near, near, CORNER, CORNER, 0, 0, 2 * CORNER, 2 * CORNER);
        JournalSprites.art(graphics, CORNERS, far, near, CORNER, CORNER, CORNER, 0, 2 * CORNER, 2 * CORNER);
        JournalSprites.art(graphics, CORNERS, near, far, CORNER, CORNER, 0, CORNER, 2 * CORNER, 2 * CORNER);
        JournalSprites.art(graphics, CORNERS, far, far, CORNER, CORNER, CORNER, CORNER, 2 * CORNER, 2 * CORNER);
        graphics.pose().popPose();
    }
}
