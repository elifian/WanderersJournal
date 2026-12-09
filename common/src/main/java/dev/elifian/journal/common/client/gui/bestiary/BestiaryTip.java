package dev.elifian.journal.common.client.gui.bestiary;

import dev.elifian.journal.common.client.gui.JournalTooltip;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class BestiaryTip {

    private @Nullable Content content;

    public void clear() {
        content = null;
    }

    public void show(Component text) {
        content = (graphics, font, mouseX, mouseY) -> JournalTooltip.render(graphics, font, text, mouseX, mouseY);
    }

    public void showLines(List<Component> lines) {
        content = (graphics, font, mouseX, mouseY) -> JournalTooltip.render(graphics, font, lines, mouseX, mouseY);
    }

    public void show(ItemStack stack) {
        content = (graphics, font, mouseX, mouseY) -> JournalTooltip.render(graphics, font, stack, mouseX, mouseY);
    }

    public void show(List<ItemStack> stacks) {
        content = (graphics, font, mouseX, mouseY) -> JournalTooltip.renderItems(graphics, stacks, mouseX, mouseY);
    }

    public void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        if (content != null) content.render(graphics, font, mouseX, mouseY);
    }

    private interface Content {

        void render(GuiGraphics graphics, Font font, int mouseX, int mouseY);
    }
}
