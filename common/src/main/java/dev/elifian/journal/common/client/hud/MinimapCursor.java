package dev.elifian.journal.common.client.hud;

import dev.elifian.journal.common.client.hud.MinimapEditor.Grab;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import com.mojang.blaze3d.platform.cursor.CursorType;
//#else
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
//#endif

final class MinimapCursor {

//#if MC >= 26.1
    //$$ private static final CursorType[] CURSORS = new CursorType[Grab.values().length];
//#else
    private static final long[] CURSORS = new long[Grab.values().length];
    private static @Nullable Grab shown;
//#endif

    private MinimapCursor() {
    }

//#if MC >= 26.1
    //$$ static void show(GuiGraphics graphics, @Nullable Grab grab) {
        //$$ if (grab == null) return;
        //$$ if (CURSORS[grab.ordinal()] == null) CURSORS[grab.ordinal()] = CursorType.createStandardCursor(grab.cursorShape, grab.name(), CursorType.DEFAULT);
        //$$ graphics.requestCursor(CURSORS[grab.ordinal()]);
    //$$ }
//#else
    static void show(GuiGraphics graphics, @Nullable Grab grab) {
        if (grab == shown) return;
        shown = grab;
        if (grab != null && CURSORS[grab.ordinal()] == 0L) {
            CURSORS[grab.ordinal()] = GLFW.glfwCreateStandardCursor(grab.cursorShape);
        }
        GLFW.glfwSetCursor(Minecraft.getInstance().getWindow().getWindow(), grab == null ? 0L : CURSORS[grab.ordinal()]);
    }
//#endif
}
