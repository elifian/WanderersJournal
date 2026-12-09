package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.client.hotkey.Hotkey;
import dev.elifian.journal.common.client.map.MapView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public interface MapTool {

    ResourceLocation icon();

    Hotkey hotkey();

    Component label();

    boolean available();

    boolean active();

    void toggle();

    void stop();

    void close();

    default void renderOnMap(GuiGraphics graphics, MapView view) {
    }

    default @Nullable Component renderPanel(GuiGraphics graphics, MapView view, int artMouseX, int artMouseY, float partialTick) {
        return null;
    }

    default @Nullable Component tooltip(MapView view, int mouseX, int mouseY) {
        return null;
    }

    default boolean mouseClicked(MapView view, double mouseX, double mouseY, int button) {
        return false;
    }

    default boolean mouseDragged(MapView view, double mouseX, double mouseY) {
        return false;
    }

    default boolean mouseReleased(int button) {
        return false;
    }

    default boolean mouseScrolled(double mouseX, double mouseY) {
        return false;
    }

    default boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    default boolean charTyped(char codePoint, int modifiers) {
        return false;
    }
}
