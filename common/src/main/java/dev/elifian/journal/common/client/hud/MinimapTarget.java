package dev.elifian.journal.common.client.hud;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.map.MapView;
import dev.elifian.journal.common.client.marker.MarkerClientSettings;
import dev.elifian.journal.common.client.marker.MarkerTarget;
import dev.elifian.journal.common.marker.Marker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class MinimapTarget {

    private static final ResourceLocation ARROW = WanderersJournal.id("textures/gui/journal/hud/target_arrow.png");
    private static final int ARROW_SIZE = 9;
    private static final int ARROW_TEXTURE = ARROW_SIZE * 2;
    private static final int EDGE = 6;
    private static final int MARKER_HALF = 4;
    private static final int TEXT_GAP = 2;

    private MinimapTarget() {
    }

    static void draw(GuiGraphics graphics, Font font, MapView view, LocalPlayer player) {
        Marker target = MarkerTarget.in(view.dimension());
        if (target == null) return;
        double centerX = view.left() + view.width() / 2.0;
        double centerY = view.top() + view.height() / 2.0;
        double dx = view.screenXNearest(target.x() + 0.5) - centerX;
        double dy = view.screenYNearest(target.z() + 0.5) - centerY;
        double halfWidth = view.width() / 2.0 - EDGE;
        double halfHeight = view.height() / 2.0 - EDGE;
        int textOffset = ARROW_SIZE / 2 + TEXT_GAP;
        float x;
        float y;
        float degrees;
        float textTop;
        if (Math.abs(dx) <= halfWidth && Math.abs(dy) <= halfHeight) {
            x = (float) (centerX + dx);
            y = (float) (centerY + dy) - MARKER_HALF - ARROW_SIZE / 2.0f;
            degrees = 180.0f;
            textTop = y - textOffset - font.lineHeight;
        } else {
            double reach = Math.min(halfWidth / Math.abs(dx), halfHeight / Math.abs(dy));
            x = (float) (centerX + dx * reach);
            y = (float) (centerY + dy * reach);
            degrees = (float) Math.toDegrees(Math.atan2(dy, dx)) + 90.0f;
            textTop = dy > 0.0 ? y - textOffset - font.lineHeight : y + textOffset;
        }
        graphics.pose().pushPose();
        JournalGui.translate(graphics, x, y);
        JournalGui.rotate(graphics, degrees);
        JournalSprites.blit(graphics, ARROW, -ARROW_SIZE / 2.0f, -ARROW_SIZE / 2.0f, ARROW_SIZE, ARROW_SIZE, ARROW_TEXTURE, ARROW_TEXTURE);
        graphics.pose().popPose();
        if (MarkerClientSettings.targetDistance) {
            drawDistance(graphics, font, view, MarkerTarget.distanceText(player, target), x, textTop);
        }
    }

    private static void drawDistance(GuiGraphics graphics, Font font, MapView view, String text, float centerX, float top) {
        int width = font.width(text);
        int left = Math.min(Math.max(Mth.floor(centerX - width / 2.0f), view.left() + 1), view.left() + view.width() - width - 1);
        int y = Math.min(Math.max(Mth.floor(top), view.top() + 1), view.top() + view.height() - font.lineHeight - 1);
        graphics.fill(left - 1, y - 1, left + width + 1, y + font.lineHeight, JournalPalette.PAPER_VEIL);
        graphics.drawString(font, text, left, y, JournalPalette.INK, false);
    }
}
