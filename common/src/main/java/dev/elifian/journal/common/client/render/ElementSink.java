//#file-if MC >= 26.1
package dev.elifian.journal.common.client.render;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jetbrains.annotations.Nullable;

public interface ElementSink {

    void wanderersJournal$submit(GuiElementRenderState element);

    void wanderersJournal$submitPicture(PictureInPictureRenderState picture);

    @Nullable ScreenRectangle wanderersJournal$scissor();
}
