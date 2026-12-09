package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
//#if MC >= 26.1
//#else
import com.mojang.blaze3d.systems.RenderSystem;
//#endif

public final class PageArrow {

    public static final int WIDTH = 10;
    public static final int HEIGHT = 13;
    public static final JournalButton.Art PREVIOUS = (graphics, button) -> paint(graphics, button, false);
    public static final JournalButton.Art NEXT = (graphics, button) -> paint(graphics, button, true);

    private static final ResourceLocation TEXTURE = WanderersJournal.id("textures/gui/journal/buttons/page_arrows.png");
    private static final int NUDGE = 1;

    private PageArrow() {
    }

    private static void paint(GuiGraphics graphics, JournalButton button, boolean next) {
        int nudge = button.hovered() ? next ? NUDGE : -NUDGE : 0;
        JournalSprites.art(graphics, TEXTURE, button.area().x() + nudge, button.area().y(), WIDTH, HEIGHT, next ? WIDTH : 0, button.hovered() ? HEIGHT : 0, 2 * WIDTH, 2 * HEIGHT);
//#if MC < 26.1
        RenderSystem.disableBlend();
//#endif
    }
}
