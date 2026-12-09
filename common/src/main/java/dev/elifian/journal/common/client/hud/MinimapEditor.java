package dev.elifian.journal.common.client.hud;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.map.MapSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.3
//$$ import org.lwjgl.sdl.SDLMouse;
//#else
import org.lwjgl.glfw.GLFW;
//#endif

public final class MinimapEditor {

    private static final int HANDLE = 10;
    private static final int NO_GUIDE = -1;
    private static final int SNAP_DISTANCE = 6;
    private static final int HOTBAR_HALF_WIDTH = 91;
    private static final int HOTBAR_HEIGHT = 22;
    private static final int CHAT_INPUT_HEIGHT = 14;
    private static final int MARGIN = 4;
    private static final double PERCENT = 100.0;

    private static final int[] SNAP_X = new int[11];
    private static final int[] SNAP_Y = new int[12];
    private static int snapDistance;
    private static int snapOffset;
    private static int snapLine;
    private static int guideX = NO_GUIDE;
    private static int guideY = NO_GUIDE;
    private static boolean placed;
    private static int rectLeft;
    private static int rectTop;
    private static int rectWidth;
    private static int rectHeight;
    private static @Nullable Grab grab;
    private static int dragLeft;
    private static int dragTop;
    private static int dragWidth;
    private static int dragHeight;
    private static double grabX;
    private static double grabY;

    private MinimapEditor() {
    }

    static void unplace() {
        placed = false;
    }

    static void place(Minecraft minecraft, int guiWidth, int guiHeight) {
        placed = true;
        if (grab != null && !(minecraft.screen instanceof ChatScreen)) grab = null;
        if (grab != null) {
            rectLeft = dragLeft;
            rectTop = dragTop;
            rectWidth = dragWidth;
            rectHeight = dragHeight;
            return;
        }
        rectWidth = pixels(MapSettings.minimapWidthPercent, guiHeight);
        rectHeight = pixels(MapSettings.minimapHeightPercent, guiHeight);
        MinimapCorner corner = MapSettings.minimapCorner;
        int offsetX = pixels(MapSettings.minimapOffsetXPercent, guiHeight);
        int offsetY = pixels(MapSettings.minimapOffsetYPercent, guiHeight);
        rectLeft = inside(corner.right() ? guiWidth - offsetX - rectWidth : offsetX, rectWidth, guiWidth);
        rectTop = inside(corner.bottom() ? guiHeight - offsetY - rectHeight : offsetY, rectHeight, guiHeight);
    }

    private static int inside(int start, int size, int room) {
        return Math.clamp(start, 0, Math.max(0, room - size));
    }

    public static boolean placed() {
        return placed;
    }

    public static int left() {
        return rectLeft;
    }

    public static int top() {
        return rectTop;
    }

    public static int width() {
        return rectWidth;
    }

    public static int height() {
        return rectHeight;
    }

    static void drawEditFrame(GuiGraphics graphics, Minecraft minecraft) {
        double mouseX = minecraft.mouseHandler.xpos() * graphics.guiWidth() / minecraft.getWindow().getScreenWidth();
        double mouseY = minecraft.mouseHandler.ypos() * graphics.guiHeight() / minecraft.getWindow().getScreenHeight();
        Grab shown = grab != null ? grab : hit(mouseX, mouseY);
        MinimapCursor.show(graphics, shown);
        if (shown == null) return;
        MinimapEditorFrame.draw(graphics, rectLeft, rectTop, rectWidth, rectHeight, grab != null, guideX, guideY);
    }

    public static boolean contains(double mouseX, double mouseY) {
        return hit(mouseX, mouseY) != null;
    }

    public static boolean mousePressed(Screen screen, double mouseX, double mouseY, int button) {
        if (!(screen instanceof ChatScreen)) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) return press(mouseX, mouseY);
        return button == InputConstants.MOUSE_BUTTON_MIDDLE && Minimap.mark(mouseX, mouseY);
    }

    public static boolean mouseScrolled(Screen screen, double mouseX, double mouseY, double scrollY) {
        return screen instanceof ChatScreen && Minimap.scroll(mouseX, mouseY, scrollY);
    }

    public static boolean mouseDragged(Screen screen, double mouseX, double mouseY) {
        return screen instanceof ChatScreen && drag(mouseX, mouseY, screen.width, screen.height, !Screen.hasShiftDown());
    }

    public static boolean mouseReleased(Screen screen, int button) {
        if (!(screen instanceof ChatScreen) || button != InputConstants.MOUSE_BUTTON_LEFT || !release(screen.width, screen.height)) {
            return false;
        }
        ClientSettings.saveMinimap();
        return true;
    }

    private static boolean press(double mouseX, double mouseY) {
        Grab part = hit(mouseX, mouseY);
        if (part == null) return false;
        grab = part;
        guideX = NO_GUIDE;
        guideY = NO_GUIDE;
        dragLeft = rectLeft;
        dragTop = rectTop;
        dragWidth = rectWidth;
        dragHeight = rectHeight;
        grabX = mouseX - (part.anchor.right() ? rectLeft + rectWidth : rectLeft);
        grabY = mouseY - (part.anchor.bottom() ? rectTop + rectHeight : rectTop);
        return true;
    }

    private static boolean drag(double mouseX, double mouseY, int guiWidth, int guiHeight, boolean snapping) {
        if (grab == null) return false;
        if (snapping) fillSnapLines(guiWidth, guiHeight);
        guideX = NO_GUIDE;
        guideY = NO_GUIDE;
        if (grab == Grab.MOVE) {
            int left = (int) Math.round(mouseX - grabX);
            int top = (int) Math.round(mouseY - grabY);
            if (snapping) {
                guideX = snap(left, dragWidth, SNAP_X, true);
                left += snapOffset;
                guideY = snap(top, dragHeight, SNAP_Y, true);
                top += snapOffset;
            }
            dragLeft = inside(left, dragWidth, guiWidth);
            dragTop = inside(top, dragHeight, guiHeight);
            return true;
        }
        boolean right = grab.anchor.right();
        boolean bottom = grab.anchor.bottom();
        int edgeX = (int) Math.round(mouseX - grabX);
        int edgeY = (int) Math.round(mouseY - grabY);
        if (snapping) {
            guideX = snap(edgeX, 0, SNAP_X, false);
            edgeX += snapOffset;
            guideY = snap(edgeY, 0, SNAP_Y, false);
            edgeY += snapOffset;
        }
        int rightEdge = dragLeft + dragWidth;
        int bottomEdge = dragTop + dragHeight;
        dragWidth = right ? extent(edgeX - dragLeft, MapSettings.MIN_MINIMAP_WIDTH_PERCENT, MapSettings.MAX_MINIMAP_WIDTH_PERCENT, guiWidth - dragLeft, guiHeight) : extent(rightEdge - edgeX, MapSettings.MIN_MINIMAP_WIDTH_PERCENT, MapSettings.MAX_MINIMAP_WIDTH_PERCENT, rightEdge, guiHeight);
        dragHeight = bottom ? extent(edgeY - dragTop, MapSettings.MIN_MINIMAP_HEIGHT_PERCENT, MapSettings.MAX_MINIMAP_HEIGHT_PERCENT, guiHeight - dragTop, guiHeight) : extent(bottomEdge - edgeY, MapSettings.MIN_MINIMAP_HEIGHT_PERCENT, MapSettings.MAX_MINIMAP_HEIGHT_PERCENT, bottomEdge, guiHeight);
        if (!right) dragLeft = rightEdge - dragWidth;
        if (!bottom) dragTop = bottomEdge - dragHeight;
        return true;
    }

    private static boolean release(int guiWidth, int guiHeight) {
        if (grab == null) return false;
        grab = null;
        boolean right = dragLeft + dragWidth / 2.0 > guiWidth / 2.0;
        boolean bottom = dragTop + dragHeight / 2.0 > guiHeight / 2.0;
        MapSettings.minimapWidthPercent = Math.clamp(percent(dragWidth, guiHeight), MapSettings.MIN_MINIMAP_WIDTH_PERCENT, MapSettings.MAX_MINIMAP_WIDTH_PERCENT);
        MapSettings.minimapHeightPercent = Math.clamp(percent(dragHeight, guiHeight), MapSettings.MIN_MINIMAP_HEIGHT_PERCENT, MapSettings.MAX_MINIMAP_HEIGHT_PERCENT);
        MapSettings.minimapCorner = bottom ? (right ? MinimapCorner.BOTTOM_RIGHT : MinimapCorner.BOTTOM_LEFT) : (right ? MinimapCorner.TOP_RIGHT : MinimapCorner.TOP_LEFT);
        MapSettings.minimapOffsetXPercent = Math.clamp(percent(right ? guiWidth - dragLeft - dragWidth : dragLeft, guiHeight), 0.0, PERCENT);
        MapSettings.minimapOffsetYPercent = Math.clamp(percent(bottom ? guiHeight - dragTop - dragHeight : dragTop, guiHeight), 0.0, PERCENT);
        return true;
    }

    private static @Nullable Grab hit(double mouseX, double mouseY) {
        if (!placed || mouseX < rectLeft || mouseX >= rectLeft + rectWidth || mouseY < rectTop || mouseY >= rectTop + rectHeight) {
            return null;
        }
        boolean nearLeft = mouseX < rectLeft + HANDLE;
        boolean nearRight = mouseX >= rectLeft + rectWidth - HANDLE;
        boolean nearTop = mouseY < rectTop + HANDLE;
        boolean nearBottom = mouseY >= rectTop + rectHeight - HANDLE;
        if (!(nearLeft || nearRight) || !(nearTop || nearBottom)) return Grab.MOVE;
        if (nearTop) return nearLeft ? Grab.TOP_LEFT : Grab.TOP_RIGHT;
        return nearRight ? Grab.BOTTOM_RIGHT : Grab.BOTTOM_LEFT;
    }

    private static void fillSnapLines(int guiWidth, int guiHeight) {
        SNAP_X[0] = 0;
        SNAP_X[1] = guiWidth;
        SNAP_X[2] = guiWidth / 2;
        SNAP_X[3] = guiWidth / 2 - HOTBAR_HALF_WIDTH;
        SNAP_X[4] = guiWidth / 2 + HOTBAR_HALF_WIDTH;
        SNAP_X[5] = MARGIN;
        SNAP_X[6] = guiWidth - MARGIN;
        SNAP_X[7] = 2 * MARGIN;
        SNAP_X[8] = guiWidth - 2 * MARGIN;
        SNAP_X[9] = guiWidth / 4;
        SNAP_X[10] = guiWidth * 3 / 4;
        SNAP_Y[0] = 0;
        SNAP_Y[1] = guiHeight;
        SNAP_Y[2] = guiHeight / 2;
        SNAP_Y[3] = guiHeight - HOTBAR_HEIGHT;
        SNAP_Y[4] = guiHeight - CHAT_INPUT_HEIGHT;
        SNAP_Y[5] = MARGIN;
        SNAP_Y[6] = guiHeight - MARGIN;
        SNAP_Y[7] = 2 * MARGIN;
        SNAP_Y[8] = guiHeight - 2 * MARGIN;
        SNAP_Y[9] = guiHeight / 4;
        SNAP_Y[10] = guiHeight * 3 / 4;
        SNAP_Y[11] = guiHeight - HOTBAR_HEIGHT - MARGIN;
    }

    private static int snap(int start, int size, int[] lines, boolean wholeSpan) {
        snapDistance = SNAP_DISTANCE + 1;
        snapOffset = 0;
        snapLine = NO_GUIDE;
        nearest(start, lines);
        if (wholeSpan) {
            nearest(start + size, lines);
            nearest(start + size / 2, lines);
        }
        return snapLine;
    }

    private static void nearest(int edge, int[] lines) {
        for (int line : lines) {
            int distance = Math.abs(line - edge);
            if (distance >= snapDistance) continue;
            snapDistance = distance;
            snapOffset = line - edge;
            snapLine = line;
        }
    }

    private static int extent(int wanted, double minPercent, double maxPercent, int room, int guiHeight) {
        int min = pixels(minPercent, guiHeight);
        return Math.clamp(wanted, min, Math.max(min, Math.min(pixels(maxPercent, guiHeight), room)));
    }

    private static int pixels(double percent, int guiHeight) {
        return (int) Math.round(percent * guiHeight / PERCENT);
    }

    private static double percent(int pixels, int guiHeight) {
        return Math.round(pixels * 10000.0 / guiHeight) / PERCENT;
    }

    enum Grab {
        TOP_LEFT(MinimapCorner.TOP_LEFT, GLFW.GLFW_RESIZE_NWSE_CURSOR),
        TOP_RIGHT(MinimapCorner.TOP_RIGHT, GLFW.GLFW_RESIZE_NESW_CURSOR),
        BOTTOM_RIGHT(MinimapCorner.BOTTOM_RIGHT, GLFW.GLFW_RESIZE_NWSE_CURSOR),
        BOTTOM_LEFT(MinimapCorner.BOTTOM_LEFT, GLFW.GLFW_RESIZE_NESW_CURSOR),
        MOVE(MinimapCorner.TOP_LEFT, GLFW.GLFW_RESIZE_ALL_CURSOR);

        private final MinimapCorner anchor;
        final int cursorShape;

        Grab(MinimapCorner anchor, int cursorShape) {
            this.anchor = anchor;
            this.cursorShape = cursorShape;
        }
    }
}
