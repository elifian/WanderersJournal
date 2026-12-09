//#file-if MC >= 26.1
package dev.elifian.journal.common.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.elifian.journal.common.mixin.client.GameRendererAccessor;
import dev.elifian.journal.common.mixin.client.GuiRendererAccessor;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.jetbrains.annotations.Nullable;
//#if MC < 26.2
//$$ import net.minecraft.client.renderer.fog.FogRenderer;
//#endif

public final class GuiTarget {

    private static final GuiRenderState STATE = new GuiRenderState();

    private static @Nullable RenderTarget drawing;

    private GuiTarget() {
    }

    public static void draw(RenderTarget target, float left, float top, float right, float bottom, Consumer<GuiGraphicsExtractor> content) {
        Minecraft minecraft = Minecraft.getInstance();
        GameRendererAccessor gameRenderer = (GameRendererAccessor) minecraft.gameRenderer;
        WindowRenderState window = minecraft.gameRenderer.gameRenderState().windowRenderState;
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(minecraft, STATE, Integer.MIN_VALUE, Integer.MIN_VALUE);
        graphics.pose().scale(target.width / ((right - left) * window.guiScale), target.height / ((bottom - top) * window.guiScale));
        graphics.pose().translate(-left, -top);
        drawing = target;
        content.accept(graphics);
        GuiRenderer renderer = gameRenderer.wanderersJournal$guiRenderer();
        GuiRendererAccessor access = (GuiRendererAccessor) renderer;
        GuiRenderState screen = access.wanderersJournal$renderState();
        int windowWidth = window.width;
        int windowHeight = window.height;
        window.width = target.width;
        window.height = target.height;
        access.wanderersJournal$setRenderState(STATE);
//#if MC >= 26.2
        renderer.render();
//#else
        //$$ renderer.render(gameRenderer.wanderersJournal$fogRenderer().getBuffer(FogRenderer.FogMode.NONE));
//#endif
        drawing = null;
        access.wanderersJournal$setRenderState(screen);
        window.width = windowWidth;
        window.height = windowHeight;
    }

    public static RenderTarget target(RenderTarget main) {
        return drawing != null ? drawing : main;
    }
}
