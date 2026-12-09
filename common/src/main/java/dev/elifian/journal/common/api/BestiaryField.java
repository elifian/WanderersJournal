package dev.elifian.journal.common.api;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** An extra block on a bestiary page, drawn below the built-in ones in journal art pixels. Client side only. */
public interface BestiaryField {

    ResourceLocation id();

    /** Blocks are stacked by ascending order. */
    int order();

    int height(BestiaryEntry entry, int width);

    void render(GuiGraphics graphics, BestiaryEntry entry, int x, int y, int width, int mouseX, int mouseY);
}
