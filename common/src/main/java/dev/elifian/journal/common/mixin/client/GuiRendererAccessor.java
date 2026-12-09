//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin.client;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiRenderer.class)
public interface GuiRendererAccessor {

    @Accessor("renderState")
    GuiRenderState wanderersJournal$renderState();

    @Mutable
    @Accessor("renderState")
    void wanderersJournal$setRenderState(GuiRenderState state);
}
