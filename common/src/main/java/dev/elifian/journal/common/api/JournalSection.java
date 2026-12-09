package dev.elifian.journal.common.api;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * One section of the journal, opened by its tab on the left edge. Client side only. Coordinates passed to the callbacks are screen
 * coordinates; {@link #open} gives the section the content area of its layout.
 */
public interface JournalSection {

    ResourceLocation id();

    Component title();

    TabShape tab();

    default TabEdge tabEdge() {
        return TabEdge.RIGHT;
    }

    /** A 16x16 icon centred on the tab, shrunk to fit a narrow tab; without one the tab is bare. */
    default @Nullable ResourceLocation icon() {
        return null;
    }

    SectionLayout layout();

    /** Whether the journal shows this section; asked each time the journal opens. */
    default boolean shown() {
        return true;
    }

    /** Whether the compass attached to the journal would cover controls on this section's pages; the journal then leaves it out here unless the player turned that off. */
    default boolean hidesCompass() {
        return false;
    }

    /** Number of pages for a {@link SectionLayout#SPREAD} section; the journal shows two per spread. Ignored for wide sections. */
    default int pages() {
        return 1;
    }

    /** Called when the section becomes visible and whenever the screen is resized, with its content area in screen pixels. */
    void open(int left, int top, int width, int height);

    default void close() {
    }

    /** Draws the visible content; {@code page} is the left page of the current spread, 0 for wide sections. */
    void render(GuiGraphics graphics, int page, int mouseX, int mouseY, float partialTick);

    default boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }

    default boolean mouseReleased(double mouseX, double mouseY, int button) {
        return false;
    }

    default boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return false;
    }

    default boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return false;
    }

    default boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    default boolean charTyped(char codePoint, int modifiers) {
        return false;
    }
}
