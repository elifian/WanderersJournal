package dev.elifian.journal.common.client.stroke;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapOverlay;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.ColorMesh;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.MarkerText;
import dev.elifian.journal.common.client.map.MapZoomStore;
import dev.elifian.journal.common.client.stroke.ClientStrokes.Drawn;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.stroke.Stroke;
import dev.elifian.journal.common.stroke.StrokeStyle;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

public final class StrokeOverlay implements MapOverlay {

    private static final float HIT_SLACK = 3.0f;
    private static final float CULL_MARGIN = 8.0f;
    private static final int MAX_PATTERN_SCALE = 1 << 16;
    private static final int OPAQUE = 0xFF000000;
    /** Dots of a dashless style are this much wider than the line, so a dotted line reads as heavy as a solid one of the same width. */
    private static final float DOT_SCALE = 1.5f;
    /** Least distance between dot centres in dot sizes; the pattern doubles its period until it fits, so dots stay apart at any zoom. */
    private static final float DOT_SPACING = 4.0f;
    private static final float[] CLIP = new float[2];

    @Override
    public void render(GuiGraphics graphics, MapProjection projection, int mouseX, int mouseY, float partialTick) {
        if (projection.kind() == MapKind.SCRAP || !ClientModules.enabled(JournalModule.DRAWING)) return;
        boolean compact = projection.compact();
        Stroke editing = compact ? null : Pen.editing();
        Stroke pending = compact ? null : Pen.pending();
        Stroke drawing = compact ? null : Pen.drawing();
        ColorMesh mesh = new ColorMesh(graphics);
        for (Drawn drawn : ClientStrokes.all()) {
            Stroke stroke = drawn.stroke();
            if (!stroke.dim().equals(projection.dimension()) || editing != null && stroke.id().equals(editing.id())) {
                continue;
            }
            double shiftX = shiftX(projection, stroke);
            double shiftY = shiftY(projection, stroke);
            if (inside(projection, drawn, shiftX, shiftY)) {
                paint(mesh, projection, stroke, shiftX, shiftY, OPAQUE);
            }
        }
        if (pending != null && pending.dim().equals(projection.dimension())) {
            paint(mesh, projection, pending, OPAQUE);
        }
        if (editing != null && editing.dim().equals(projection.dimension())) {
            paint(mesh, projection, editing, (int) (0xFF * (0.65f + 0.35f * (float) Math.sin(Util.getMillis() / 150.0))) << 24);
        }
        if (drawing != null && drawing.dim().equals(projection.dimension())) {
            paint(mesh, projection, drawing, OPAQUE);
        }
        mesh.draw(graphics);
    }

    public static void draw(GuiGraphics graphics, MapProjection projection, Collection<Stroke> strokes) {
        ColorMesh mesh = new ColorMesh(graphics);
        for (Stroke stroke : strokes) {
            if (stroke.dim().equals(projection.dimension())) paint(mesh, projection, stroke, OPAQUE);
        }
        mesh.draw(graphics);
    }

    @Override
    public List<Component> tooltip(MapProjection projection, int mouseX, int mouseY) {
        if (projection.compact() || !ClientModules.enabled(JournalModule.DRAWING) || Pen.active() || Pen.editing() != null) {
            return List.of();
        }
        Stroke stroke = strokeAt(projection, mouseX, mouseY);
        if (stroke == null || ClientStrokes.own(stroke)) return List.of();
        return List.of(Component.translatable("stroke.wanderers_journal.owner", MarkerText.owner(stroke.owner())));
    }

    @Override
    public boolean mouseClicked(MapProjection projection, double mouseX, double mouseY, int button) {
        if (projection.compact() || !ClientModules.enabled(JournalModule.DRAWING) || Pen.active() || button != InputConstants.MOUSE_BUTTON_LEFT && button != InputConstants.MOUSE_BUTTON_RIGHT) {
            return false;
        }
        Stroke stroke = strokeAt(projection, mouseX, mouseY);
        if (stroke == null || !ClientStrokes.editable(stroke)) return false;
        if (button == InputConstants.MOUSE_BUTTON_LEFT) {
            Pen.select(stroke);
            return true;
        }
        JournalSounds.delete();
        if (Pen.editing() != null && Pen.editing().id().equals(stroke.id())) Pen.cancelEdit();
        ClientStrokes.delete(stroke);
        return true;
    }

    static @Nullable Stroke strokeAt(MapProjection projection, double mouseX, double mouseY) {
        Stroke found = null;
        for (Drawn drawn : ClientStrokes.all()) {
            Stroke stroke = drawn.stroke();
            if (!stroke.dim().equals(projection.dimension())) continue;
            double shiftX = shiftX(projection, stroke);
            double shiftY = shiftY(projection, stroke);
            if (inside(projection, drawn, shiftX, shiftY) && distance(projection, stroke, shiftX, shiftY, mouseX, mouseY) <= thickness(projection, stroke.width()) / 2.0f + HIT_SLACK) {
                found = stroke;
            }
        }
        return found;
    }

    private static double distance(MapProjection projection, Stroke stroke, double shiftX, double shiftY, double pointX, double pointY) {
        double startX = projection.screenX(stroke.x()[0] + 0.5) + shiftX;
        double startY = projection.screenY(stroke.z()[0] + 0.5) + shiftY;
        double nearest = Math.hypot(pointX - startX, pointY - startY);
        for (int i = 1; i < stroke.points(); i++) {
            double endX = projection.screenX(stroke.x()[i] + 0.5) + shiftX;
            double endY = projection.screenY(stroke.z()[i] + 0.5) + shiftY;
            nearest = Math.min(nearest, Stroke.distanceToSegment(pointX, pointY, startX, startY, endX, endY));
            startX = endX;
            startY = endY;
        }
        return nearest;
    }

    private static double shiftX(MapProjection projection, Stroke stroke) {
        double x = stroke.x()[0] + 0.5;
        return projection.screenXNearest(x) - projection.screenX(x);
    }

    private static double shiftY(MapProjection projection, Stroke stroke) {
        double z = stroke.z()[0] + 0.5;
        return projection.screenYNearest(z) - projection.screenY(z);
    }

    private static boolean inside(MapProjection projection, Drawn drawn, double shiftX, double shiftY) {
        double left = projection.screenX(drawn.minX()) + shiftX;
        double right = projection.screenX(drawn.maxX() + 1) + shiftX;
        double top = projection.screenY(drawn.minZ()) + shiftY;
        double bottom = projection.screenY(drawn.maxZ() + 1) + shiftY;
        return right >= projection.left() - CULL_MARGIN && left <= projection.left() + projection.width() + CULL_MARGIN && bottom >= projection.top() - CULL_MARGIN && top <= projection.top() + projection.height() + CULL_MARGIN;
    }

    static float thickness(MapProjection projection, int width) {
        // A scrap keeps the line as wide in blocks as the viewer's journal map shows it at its remembered zoom.
        if (projection.kind() == MapKind.SCRAP) return (float) (width * JournalGui.scale() * projection.scale() / MapZoomStore.scale(projection.dimension()));
        return projection.compact() ? (width + 1) / 2 : width * JournalGui.scale();
    }

    private static void paint(ColorMesh mesh, MapProjection projection, Stroke stroke, int alpha) {
        paint(mesh, projection, stroke, shiftX(projection, stroke), shiftY(projection, stroke), alpha);
    }

    private static void paint(ColorMesh mesh, MapProjection projection, Stroke stroke, double shiftX, double shiftY, int alpha) {
        float guiScale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float thickness = thickness(projection, stroke.width());
        Line line = new Line(mesh, alpha | stroke.rgb() & 0xFFFFFF, thickness, Math.round(thickness * guiScale) % 2 == 1 ? 0.5f : 0.0f, guiScale);
        float startX = line.snap(projection.screenX(stroke.x()[0] + 0.5) + shiftX);
        float startY = line.snap(projection.screenY(stroke.z()[0] + 0.5) + shiftY);
        if (stroke.points() == 1) {
            line.dot(startX, startY);
            return;
        }
        StrokeStyle style = ClientStrokeStyles.get(stroke.style());
        float dash = 0.0f;
        float period = 0.0f;
        if (!style.solid()) {
            int patternScale = 1;
            float least = style.dash() == 0.0f ? thickness * DOT_SCALE * DOT_SPACING : thickness * 2.0f;
            while (style.gap() * projection.scale() * patternScale < least && patternScale < MAX_PATTERN_SCALE) {
                patternScale *= 2;
            }
            dash = (float) (style.dash() * projection.scale() * patternScale);
            period = dash + (float) (style.gap() * projection.scale() * patternScale);
        }
        float travelled = 0.0f;
        for (int i = 1; i < stroke.points(); i++) {
            float endX = line.snap(projection.screenX(stroke.x()[i] + 0.5) + shiftX);
            float endY = line.snap(projection.screenY(stroke.z()[i] + 0.5) + shiftY);
            float length = (float) Math.hypot(endX - startX, endY - startY);
            if (style.solid()) line.segment(startX, startY, endX, endY, 0.0f, length, length);
            else line.pattern(projection, startX, startY, endX, endY, length, travelled, dash, period);
            travelled += length;
            startX = endX;
            startY = endY;
        }
    }

    private record Line(ColorMesh mesh, int colour, float thickness, float snapOffset, float guiScale) {

        float snap(double screen) {
            return (Math.round(screen * guiScale - snapOffset) + snapOffset) / guiScale;
        }

        void dot(float x, float y) {
            square(x, y, thickness / 2.0f);
        }

        private void square(float x, float y, float half) {
            quad(x - half, y - half, x - half, y + half, x + half, y + half, x + half, y - half);
        }

        void pattern(MapProjection projection, float startX, float startY, float endX, float endY, float length, float travelled, float dash, float period) {
            if (length == 0.0f || !visible(projection, startX, startY, endX, endY)) return;
            float from = travelled + CLIP[0] * length;
            float to = travelled + CLIP[1] * length;
            for (float on = (float) Math.floor(from / period) * period; on < to; on += period) {
                float pieceFrom = Math.max(on, from);
                float pieceTo = Math.min(on + dash, to);
                if (pieceTo < pieceFrom || pieceTo == pieceFrom && on < from) continue;
                if (dash == 0.0f) {
                    float along = (pieceFrom - travelled) / length;
                    square(startX + (endX - startX) * along, startY + (endY - startY) * along, thickness * DOT_SCALE / 2.0f);
                } else {
                    segment(startX, startY, endX, endY, pieceFrom - travelled, pieceTo - travelled, length);
                }
            }
        }

        private boolean visible(MapProjection projection, float startX, float startY, float endX, float endY) {
            float margin = thickness;
            float deltaX = endX - startX;
            float deltaY = endY - startY;
            CLIP[0] = 0.0f;
            CLIP[1] = 1.0f;
            return clip(-deltaX, startX - (projection.left() - margin)) && clip(deltaX, projection.left() + projection.width() + margin - startX) && clip(-deltaY, startY - (projection.top() - margin)) && clip(deltaY, projection.top() + projection.height() + margin - startY);
        }

        private static boolean clip(float direction, float distance) {
            if (direction == 0.0f) return distance >= 0.0f;
            float crossing = distance / direction;
            if (direction < 0.0f) CLIP[0] = Math.max(CLIP[0], crossing);
            else CLIP[1] = Math.min(CLIP[1], crossing);
            return CLIP[0] <= CLIP[1];
        }

        void segment(float startX, float startY, float endX, float endY, float from, float to, float length) {
            if (length == 0.0f) {
                dot(startX, startY);
                return;
            }
            float half = thickness / 2.0f;
            float directionX = (endX - startX) / length;
            float directionY = (endY - startY) / length;
            float fromX = startX + directionX * (from - half);
            float fromY = startY + directionY * (from - half);
            float toX = startX + directionX * (to + half);
            float toY = startY + directionY * (to + half);
            float normalX = -directionY * half;
            float normalY = directionX * half;
            quad(fromX + normalX, fromY + normalY, fromX - normalX, fromY - normalY, toX - normalX, toY - normalY, toX + normalX, toY + normalY);
        }

        private void quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3) {
            mesh.vertex(x0, y0, colour);
            mesh.vertex(x1, y1, colour);
            mesh.vertex(x2, y2, colour);
            mesh.vertex(x3, y3, colour);
        }
    }
}
