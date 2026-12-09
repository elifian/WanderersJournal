package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.item.ink.JournalInk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class InkGauge {

    public static final int HEIGHT = 8;
    private static final int BAR_HEIGHT = 3;
    private static final int GAP = 3;
    private static final int FULL_BLOCKS = 2048;
    private static final int SPENT_ALPHA = 0x80000000;

    private InkGauge() {
    }

    public static @Nullable Component render(GuiGraphics graphics, int left, int top, int rgb, int cost, int barWidth) {
        Font font = JournalFonts.font();
        ItemStack journal = JournalItems.find(Minecraft.getInstance().player);
        DyeColor dye = JournalInk.nearestDye(rgb);
        int dyeInk = journal.isEmpty() ? 0 : JournalInk.dye(journal, dye);
        int universal = journal.isEmpty() ? 0 : JournalInk.universal(journal);
        int dyeSpent = Math.min(cost, dyeInk);
        int x = bar(graphics, font, left, top, barWidth, dyeInk, dyeSpent, 0xFF000000 | JournalInk.color(dye));
        int right = bar(graphics, font, x + GAP * 2, top, barWidth, universal, Math.min(cost - dyeSpent, universal), JournalPalette.INK_SOFT);
        boolean hovered = JournalGui.controls().region(graphics, new Area(left, top, right - left, HEIGHT));
        return hovered ? Component.translatable("stroke.wanderers_journal.toolbar.ink", Component.translatable("color.minecraft." + dye.getName()), JournalInk.drops(dyeInk), JournalInk.drops(universal)) : null;
    }

    private static int bar(GuiGraphics graphics, Font font, int left, int top, int width, int blocks, int spent, int colour) {
        int barTop = top + (HEIGHT - BAR_HEIGHT) / 2;
        int filled = filled(width, blocks);
        int kept = filled(width, blocks - spent);
        graphics.fill(left, barTop, left + width, barTop + BAR_HEIGHT, JournalPalette.INK_FADED);
        graphics.fill(left, barTop, left + kept, barTop + BAR_HEIGHT, colour);
        graphics.fill(left + kept, barTop, left + filled, barTop + BAR_HEIGHT, SPENT_ALPHA | colour & 0xFFFFFF);
        String count = count(JournalInk.drops(blocks));
        graphics.drawString(font, count, left + width + GAP, top, JournalPalette.INK, false);
        return left + width + GAP + font.width(count);
    }

    private static String count(long drops) {
        if (drops < 10_000) return Long.toString(drops);
        if (drops < 1_000_000) return drops / 1000 + "k";
        return drops / 1_000_000 + "M";
    }

    private static int filled(int width, int blocks) {
        return Math.round(width * Math.min(1.0f, blocks / (float) FULL_BLOCKS));
    }
}
