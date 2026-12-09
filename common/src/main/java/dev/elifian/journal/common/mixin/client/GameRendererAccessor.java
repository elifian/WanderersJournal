//#file-if MC >= 26.1
package dev.elifian.journal.common.mixin.client;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if MC < 26.2
//$$ import net.minecraft.client.renderer.fog.FogRenderer;
//#endif

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {

    @Accessor("guiRenderer")
    GuiRenderer wanderersJournal$guiRenderer();

//#if MC < 26.2
    //$$ @Accessor("fogRenderer")
    //$$ FogRenderer wanderersJournal$fogRenderer();
//#endif
}
