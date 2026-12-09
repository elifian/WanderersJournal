package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.Window;
import dev.elifian.journal.common.api.JournalPalette;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
//#if MC >= 26.1
//$$ import net.minecraft.client.gui.screens.Screen;
//$$ import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
//$$ import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
//$$ import net.minecraft.core.component.DataComponents;
//#endif

public final class JournalTooltip {

    private static final int WRAP = 180;
    private static final int PAD_X = 4;
    private static final int PAD_Y = 3;
    private static final int LINE_GAP = 1;
    private static final int ITEM_SIZE = 16;
    private static final int ITEM_GAP = 2;
    private static final int ITEM_COLUMNS = 8;
    private static final int CURSOR_OFFSET = 12;
    private static final int SCREEN_MARGIN = 4;
    // Window height in pixels per letter pixel at size 1: 1080p draws letters with 2-pixel dots, 1440p with 3, 2160p with 5.
    private static final double WINDOW_HEIGHT_PER_PIXEL = 480.0;
    private static final NineSlice PANEL = NineSlice.ui("frames/tooltip");
    private static final float Z = 400.0f;
    private static final List<Consumer<GuiGraphics>> DEFERRED = new ArrayList<>();

    private static boolean deferring;
    private static float size = 1.0f;

    private JournalTooltip() {
    }

    public static void setSize(float tooltipSize) {
        size = tooltipSize;
    }

    static void defer() {
        deferring = true;
    }

    static void drawDeferred(GuiGraphics graphics, boolean show) {
        deferring = false;
        if (show) for (Consumer<GuiGraphics> tooltip : DEFERRED) tooltip.accept(graphics);
        DEFERRED.clear();
    }

    public static void render(GuiGraphics graphics, Font font, Component text, int mouseX, int mouseY) {
        render(graphics, font, List.of(text), mouseX, mouseY);
    }

    public static void render(GuiGraphics graphics, Font font, ItemStack stack, int mouseX, int mouseY) {
        if (deferring) {
            DEFERRED.add(target -> render(target, font, stack, mouseX, mouseY));
            return;
        }
        float snapped = snappedScale();
        graphics.pose().pushPose();
        JournalGui.scale(graphics, snapped, snapped);
        itemTooltip(graphics, font, stack, Math.round(mouseX / snapped), Math.round(mouseY / snapped));
        graphics.pose().popPose();
    }

    public static void render(GuiGraphics graphics, Font font, List<Component> text, int mouseX, int mouseY) {
        if (deferring) {
            DEFERRED.add(target -> render(target, font, text, mouseX, mouseY));
            return;
        }
        List<FormattedCharSequence> lines = new ArrayList<>();
        int headLines = 0;
        for (int i = 0; i < text.size(); i++) {
            lines.addAll(font.split(Component.literal(text.get(i).getString()), WRAP));
            if (i == 0) headLines = lines.size();
        }
        if (lines.isEmpty()) return;
        int textWidth = 0;
        for (FormattedCharSequence line : lines) textWidth = Math.max(textWidth, font.width(line));
        Area panel = begin(graphics, textWidth + 2 * PAD_X, lines.size() * (font.lineHeight + LINE_GAP) - LINE_GAP + 2 * PAD_Y - 1, mouseX, mouseY);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), panel.x() + PAD_X, panel.y() + PAD_Y + i * (font.lineHeight + LINE_GAP), i < headLines ? JournalPalette.INK : JournalPalette.INK_SOFT, false);
        }
        graphics.pose().popPose();
    }

    public static void renderItems(GuiGraphics graphics, List<ItemStack> stacks, int mouseX, int mouseY) {
        if (stacks.isEmpty()) return;
        if (deferring) {
            DEFERRED.add(target -> renderItems(target, stacks, mouseX, mouseY));
            return;
        }
        int columns = Math.min(stacks.size(), ITEM_COLUMNS);
        int rows = Mth.positiveCeilDiv(stacks.size(), ITEM_COLUMNS);
        int pitch = ITEM_SIZE + ITEM_GAP;
        Area panel = begin(graphics, columns * pitch - ITEM_GAP + 2 * PAD_X, rows * pitch - ITEM_GAP + 2 * PAD_X, mouseX, mouseY);
        for (int i = 0; i < stacks.size(); i++) {
            graphics.renderFakeItem(stacks.get(i), panel.x() + PAD_X + i % ITEM_COLUMNS * pitch, panel.y() + PAD_X + i / ITEM_COLUMNS * pitch);
        }
        graphics.pose().popPose();
    }

    public static Area label(GuiGraphics graphics, Font font, Component text, int x, int y, boolean hovered) {
        Area panel = new Area(x, y, font.width(text) + 2 * PAD_X, font.lineHeight + 2 * PAD_Y - 1);
        panel(graphics, panel);
        graphics.drawString(font, text, panel.x() + PAD_X, panel.y() + PAD_Y, hovered ? JournalPalette.INK_SOFT : JournalPalette.INK, false);
        return panel;
    }

    private static Area begin(GuiGraphics graphics, int width, int height, int mouseX, int mouseY) {
        float snapped = snappedScale();
        Area placed = place(graphics, Mth.ceil(width * snapped), Mth.ceil(height * snapped), mouseX, mouseY);
        graphics.pose().pushPose();
        JournalGui.lift(graphics, Z);
        JournalGui.translate(graphics, placed.x(), placed.y());
        JournalGui.scale(graphics, snapped, snapped);
        Area panel = new Area(0, 0, width, height);
        panel(graphics, panel);
        return panel;
    }

    private static float snappedScale() {
        Window window = Minecraft.getInstance().getWindow();
        double letterPixel = Math.max(1L, Math.round(window.getHeight() / WINDOW_HEIGHT_PER_PIXEL * size));
        return (float) (letterPixel / window.getGuiScale());
    }

    private static Area place(GuiGraphics graphics, int width, int height, int mouseX, int mouseY) {
        int x = mouseX + CURSOR_OFFSET;
        if (x + width > graphics.guiWidth() - SCREEN_MARGIN) x = mouseX - CURSOR_OFFSET - width;
        int y = Math.min(Math.max(mouseY - CURSOR_OFFSET, SCREEN_MARGIN), graphics.guiHeight() - height - SCREEN_MARGIN - 1);
        return new Area(x, y, width, height);
    }

    private static void panel(GuiGraphics graphics, Area panel) {
        PANEL.draw(graphics, panel.x(), panel.y(), panel.width(), panel.height() + 1);
    }

//#if MC >= 26.4
    //$$ private static void itemTooltip(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        //$$ List<ClientTooltipComponent> lines = new ArrayList<>();
        //$$ for (Component line : Screen.getTooltipFromItem(Minecraft.getInstance(), stack)) {
            //$$ lines.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        //$$ }
        //$$ stack.getTooltipImage().ifPresent(image -> lines.add(1, ClientTooltipComponent.create(image)));
        //$$ graphics.tooltip(font, lines, x, y, DefaultTooltipPositioner.INSTANCE, stack.get(DataComponents.TOOLTIP_STYLE), 1);
    //$$ }
//#elseif MC >= 26.1
    //$$ private static void itemTooltip(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        //$$ List<ClientTooltipComponent> lines = new ArrayList<>();
        //$$ for (Component line : Screen.getTooltipFromItem(Minecraft.getInstance(), stack)) {
            //$$ lines.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        //$$ }
        //$$ stack.getTooltipImage().ifPresent(image -> lines.add(1, ClientTooltipComponent.create(image)));
        //$$ graphics.tooltip(font, lines, x, y, DefaultTooltipPositioner.INSTANCE, stack.get(DataComponents.TOOLTIP_STYLE));
    //$$ }
//#else
    private static void itemTooltip(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        graphics.renderTooltip(font, stack, x, y);
    }
//#endif
}
