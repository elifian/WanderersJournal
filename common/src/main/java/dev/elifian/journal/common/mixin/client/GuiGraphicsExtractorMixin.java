//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin.client;

import dev.elifian.journal.common.client.render.ElementSink;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//#if MC >= 26.2
import java.util.Objects;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#else
//$$ import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//#endif

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsExtractorMixin implements ElementSink {

    @Shadow
    @Final
    private GuiRenderState guiRenderState;

    // Mirrors the private scissor stack, whose element type is package-private.
    @Unique
    private final Deque<ScreenRectangle> wanderersJournal$scissors = new ArrayDeque<>();

    @Override
    public void wanderersJournal$submit(GuiElementRenderState element) {
        guiRenderState.addGuiElement(element);
    }

    @Override
    public void wanderersJournal$submitPicture(PictureInPictureRenderState picture) {
        guiRenderState.addPicturesInPictureState(picture);
    }

    @Override
    public @Nullable ScreenRectangle wanderersJournal$scissor() {
        return wanderersJournal$scissors.peek();
    }
//#if MC >= 26.2

    @Shadow
    public abstract int guiWidth();

    @Shadow
    public abstract int guiHeight();

    // Repeats the private stack's intersection, since its push no longer returns the new top.
    @ModifyArg(method = "enableScissor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor$ScissorStack;push(Lnet/minecraft/client/gui/navigation/ScreenRectangle;)V"))
    private ScreenRectangle wanderersJournal$pushScissor(ScreenRectangle rectangle) {
        ScreenRectangle last = Objects.requireNonNullElse(wanderersJournal$scissors.peek(), new ScreenRectangle(0, 0, guiWidth(), guiHeight()));
        wanderersJournal$scissors.push(Objects.requireNonNullElse(rectangle.intersection(last), ScreenRectangle.empty()));
        return rectangle;
    }

    @Inject(method = "disableScissor", at = @At("HEAD"))
    private void wanderersJournal$popScissor(CallbackInfo callback) {
        wanderersJournal$scissors.pop();
    }
//#else
//$$
    //$$ @ModifyExpressionValue(method = "enableScissor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor$ScissorStack;push(Lnet/minecraft/client/gui/navigation/ScreenRectangle;)Lnet/minecraft/client/gui/navigation/ScreenRectangle;"))
    //$$ private ScreenRectangle wanderersJournal$pushScissor(ScreenRectangle top) {
        //$$ wanderersJournal$scissors.push(top);
        //$$ return top;
    //$$ }
//$$
    //$$ @ModifyExpressionValue(method = "disableScissor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor$ScissorStack;pop()Lnet/minecraft/client/gui/navigation/ScreenRectangle;"))
    //$$ private ScreenRectangle wanderersJournal$popScissor(ScreenRectangle top) {
        //$$ wanderersJournal$scissors.pop();
        //$$ return top;
    //$$ }
//#endif
}
