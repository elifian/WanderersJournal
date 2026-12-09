package dev.elifian.journal.fabric.mixin.client;

import dev.elifian.journal.common.client.hud.MinimapEditor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
//#if MC >= 26.1
//$$ import net.minecraft.client.input.MouseButtonEvent;
//#endif

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin extends Screen {

    protected ChatScreenMixin(Component title) {
        super(title);
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        //$$ double mouseX = event.x();
        //$$ double mouseY = event.y();
//#else
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
//#endif
        return MinimapEditor.mouseDragged(this, mouseX, mouseY) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }
}
