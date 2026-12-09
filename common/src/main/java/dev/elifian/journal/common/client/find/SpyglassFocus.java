package dev.elifian.journal.common.client.find;

import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalLayout;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.find.FindEntry;
import dev.elifian.journal.common.find.FindService;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.s2c.FindSightS2CPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class SpyglassFocus {

    private static final double STRENGTH = 0.18;
    private static final double SECONDS = 0.35;
    private static final int SETTLE_TICKS = 10;
    private static final int NOTE_OFFSET = 24;
    private static final int NOTE_PADDING = 4;
    private static final int EDGE_SLANT = 1;
    private static final float STROKE_MILLIS = 45.0f;
    private static final int QUILL_TIP_X = 1;
    private static final int QUILL_TIP_Y = 14;

    private static final NineSlice NOTE = NineSlice.art("hud/spyglass_note", 24, 6, NineSlice.Fill.STRETCH);

    private static @Nullable ResourceLocation find;
    private static @Nullable String name;
    private static int totalTicks = 1;
    private static long sightMillis;
    private static int writtenLetters;
    private static double amount;
    private static long lastMillis;

    private SpyglassFocus() {
    }

    public static void accept(FindSightS2CPacket data) {
        find = data.find().orElse(null);
        totalTicks = Math.max(1, data.totalTicks());
        sightMillis = Util.getMillis();
        writtenLetters = -1;
        name = null;
    }

    public static double fov(double fov) {
        long now = Util.getMillis();
        double step = Math.clamp((now - lastMillis) / 1000.0, 0.0, 0.1) / SECONDS;
        lastMillis = now;
        double target = focused() && ClientSettings.FINDS_SPYGLASS_FOCUS.on() ? 1.0 : 0.0;
        amount = Math.clamp(target > amount ? amount + step : amount - step, 0.0, 1.0);
        return fov * (1.0 - STRENGTH * amount * amount * (3.0 - 2.0 * amount));
    }

    public static void render(GuiGraphics graphics) {
        if (!focused() || !ClientSettings.FINDS_SPYGLASS_NAME.on()) return;
        float progress = Math.clamp((Util.getMillis() - sightMillis) / (totalTicks * 50.0f), 0.0f, 1.0f);
        Font font = JournalFonts.font();
        if (name == null) name = name();
        int textWidth = font.width(name);
        int left = (graphics.guiWidth() - textWidth) / 2 - NOTE_PADDING;
        int top = graphics.guiHeight() / 2 + NOTE_OFFSET;
        int right = left + textWidth + 2 * NOTE_PADDING;
        int bottom = top + font.lineHeight + 2 * NOTE_PADDING;
        NOTE.draw(graphics, left - 1, top - 1, right - left + 2, bottom - top + 2);
        int textX = left + NOTE_PADDING;
        int textY = top + NOTE_PADDING;
        float letters = progress * name.length();
        int whole = (int) letters;
        if (whole != writtenLetters && whole < name.length()) JournalSounds.write();
        writtenLetters = whole;
        String writtenText = name.substring(0, whole);
        int written = font.width(writtenText);
        float pen = written;
        graphics.drawString(font, writtenText, textX, textY, JournalPalette.INK, false);
        if (whole < name.length()) {
            String letter = name.substring(whole, whole + 1);
            writeLetter(graphics, font, letter, textX + written, textY, letters - whole);
            pen += font.width(letter) * (letters - whole);
        }
        if (progress < 1.0f) {
            drawQuill(graphics, textX + pen, textY + 1 + (font.lineHeight - 2) * (0.5f + 0.5f * Mth.sin(Util.getMillis() / STROKE_MILLIS)));
        }
    }

    private static void writeLetter(GuiGraphics graphics, Font font, String letter, int x, int y, float fraction) {
        float edge = fraction * (font.width(letter) + font.lineHeight * EDGE_SLANT);
        for (int row = 0; row < font.lineHeight; row++) {
            int reach = Math.round(edge - row * EDGE_SLANT);
            if (reach <= 0) continue;
            graphics.enableScissor(x, y + row, x + reach, y + row + 1);
            graphics.drawString(font, letter, x, y, JournalPalette.INK, false);
            graphics.disableScissor();
        }
    }

    private static void drawQuill(GuiGraphics graphics, float tipX, float tipY) {
        double pixel = Minecraft.getInstance().getWindow().getGuiScale();
        float x = JournalLayout.snap(tipX - QUILL_TIP_X, pixel);
        float y = JournalLayout.snap(tipY - QUILL_TIP_Y, pixel);
        graphics.pose().pushPose();
        JournalGui.translate(graphics, x, y);
        JournalSprites.icon(graphics, JournalSprites.PEN, 0, 0, JournalSprites.ICON_SIZE);
        graphics.pose().popPose();
    }

    private static boolean focused() {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.isScoping() || !ClientModules.enabled(JournalModule.FINDS)) {
            find = null;
            return false;
        }
        return find != null && player.getTicksUsingItem() >= SETTLE_TICKS;
    }

    private static String name() {
        FindEntry entry = ClientFinds.CATALOG.entry(find);
        return entry == null ? "???" : FindService.name(entry).getString();
    }
}
