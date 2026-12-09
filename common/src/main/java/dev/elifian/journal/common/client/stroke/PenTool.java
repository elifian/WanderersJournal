package dev.elifian.journal.common.client.stroke;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.MapTool;
import dev.elifian.journal.common.client.hotkey.Hotkey;
import dev.elifian.journal.common.client.hotkey.Hotkeys;
import dev.elifian.journal.common.client.map.MapView;
import dev.elifian.journal.common.module.JournalModule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class PenTool implements MapTool {

    @Override
    public ResourceLocation icon() {
        return JournalSprites.PEN;
    }

    @Override
    public Hotkey hotkey() {
        return Hotkeys.PEN;
    }

    @Override
    public Component label() {
        return WanderersJournal.text(Pen.active() ? "map.pen.active" : "map.pen");
    }

    @Override
    public boolean available() {
        return ClientModules.enabled(JournalModule.DRAWING);
    }

    @Override
    public boolean active() {
        return Pen.active();
    }

    @Override
    public void toggle() {
        Pen.toggle();
    }

    @Override
    public void stop() {
        Pen.stop();
    }

    @Override
    public void close() {
        Pen.close();
    }

    @Override
    public @Nullable Component renderPanel(GuiGraphics graphics, MapView view, int artMouseX, int artMouseY, float partialTick) {
        return PenToolbar.render(graphics, view.dimension(), artMouseX, artMouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MapView view, double mouseX, double mouseY, int button) {
        if (PenToolbar.mouseClicked(mouseX, mouseY, button)) return true;
        if (!Pen.active() || button != InputConstants.MOUSE_BUTTON_LEFT || Pen.panning()) return false;
        if (Pen.erasing()) Pen.startErasing(view, mouseX, mouseY);
        else Pen.begin(view, mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseDragged(MapView view, double mouseX, double mouseY) {
        return PenToolbar.mouseDragged(mouseX, mouseY) || Pen.extend(view, mouseX, mouseY) || Pen.erase(view, mouseX, mouseY);
    }

    @Override
    public boolean mouseReleased(int button) {
        boolean picked = PenToolbar.mouseReleased();
        boolean drew = button == InputConstants.MOUSE_BUTTON_LEFT && (Pen.finish() || Pen.stopErasing());
        return picked || drew;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY) {
        return PenToolbar.contains(mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return Pen.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return PenToolbar.charTyped(codePoint, modifiers);
    }
}
