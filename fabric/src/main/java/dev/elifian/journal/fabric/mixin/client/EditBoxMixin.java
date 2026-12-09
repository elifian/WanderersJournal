//#file-if MC < 26.1
package dev.elifian.journal.fabric.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.elifian.journal.fabric.client.ShadowedEditBox;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EditBox.class)
abstract class EditBoxMixin implements ShadowedEditBox {

    @Unique
    private boolean wanderersJournal$textShadow = true;

    @Override
    public void wanderersJournal$setTextShadow(boolean shadow) {
        wanderersJournal$textShadow = shadow;
    }

    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"))
    private int wanderersJournal$drawSequence(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int color, Operation<Integer> original) {
        return wanderersJournal$textShadow ? original.call(graphics, font, text, x, y, color) : graphics.drawString(font, text, x, y, color, false);
    }

    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"))
    private int wanderersJournal$drawComponent(GuiGraphics graphics, Font font, Component text, int x, int y, int color, Operation<Integer> original) {
        return wanderersJournal$textShadow ? original.call(graphics, font, text, x, y, color) : graphics.drawString(font, text, x, y, color, false);
    }

    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I"))
    private int wanderersJournal$drawString(GuiGraphics graphics, Font font, String text, int x, int y, int color, Operation<Integer> original) {
        return wanderersJournal$textShadow ? original.call(graphics, font, text, x, y, color) : graphics.drawString(font, text, x, y, color, false);
    }
}
