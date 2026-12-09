//#file-if MC < 26.1
package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

/**
 * Drawing into journal render targets in a frame space of their own: identity model-view, no scissor and the projection {@link #project} sets.
 * The screen's model-view and scissor belong to the window, not to a target; inherited, they move or clip what the target holds, and targets are
 * cached. Starts before the first target is created or resized, since both leave the window framebuffer bound; {@link #end()} restores the screen
 * state, framebuffer and viewport the pass started with.
 */
public final class OffscreenPass {

    /** Depth kept on each side of z = 0, as wide as the GUI's own range. */
    private static final float DEPTH = 10000.0f;

    private final Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
    private final VertexSorting sorting = RenderSystem.getVertexSorting();
    private final int framebuffer = GlStateManager.getBoundFramebuffer();
    private final int viewportX = GlStateManager.Viewport.x();
    private final int viewportY = GlStateManager.Viewport.y();
    private final int viewportWidth = GlStateManager.Viewport.width();
    private final int viewportHeight = GlStateManager.Viewport.height();
    private final boolean scissored = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
    private final int[] scissor = new int[4];

    public OffscreenPass() {
        GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, this.scissor);
        RenderSystem.disableScissor();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        RenderSystem.applyModelViewMatrix();
    }

    /** Inside a pass, maps the given rectangle onto the whole bound target, top-left first like the GUI. */
    public static void project(float left, float right, float bottom, float top) {
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(left, right, bottom, top, -DEPTH, DEPTH), VertexSorting.ORTHOGRAPHIC_Z);
    }

    public void end() {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(this.projection, this.sorting);
        GlStateManager._glBindFramebuffer(GlConst.GL_FRAMEBUFFER, this.framebuffer);
        GlStateManager._viewport(this.viewportX, this.viewportY, this.viewportWidth, this.viewportHeight);
        if (this.scissored) RenderSystem.enableScissor(this.scissor[0], this.scissor[1], this.scissor[2], this.scissor[3]);
        else RenderSystem.disableScissor();
    }
}
