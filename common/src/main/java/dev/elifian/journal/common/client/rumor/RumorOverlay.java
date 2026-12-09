package dev.elifian.journal.common.client.rumor;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapOverlay;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.gui.ColorMesh;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalLayout;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.MarkerText;
import dev.elifian.journal.common.client.marker.ClientMarkers;
import dev.elifian.journal.common.client.marker.MarkerOverlay;
import dev.elifian.journal.common.client.marker.MarkerTypes;
import dev.elifian.journal.common.rumor.Rumor;
import dev.elifian.journal.common.rumor.RumorCircle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class RumorOverlay implements MapOverlay {

    private static final float CLEARING_SHARE = 0.75f;
    private static final int CIRCLE_COLOR = 0x70000000 | JournalPalette.INK & 0xFFFFFF;
    private static final int DASH_PIXELS = 3;
    private static final int DASH_PERIOD_PIXELS = 5;
    private static final int ICON_MARGIN_PIXELS = 3;

    @Override
    public void render(GuiGraphics graphics, MapProjection projection, int mouseX, int mouseY, float partialTick) {
        List<RumorCircle> rumors = ClientRumors.all();
        if (rumors.isEmpty() || hidden(projection)) return;
        if (RumorClientSettings.showCircle) drawCircles(graphics, projection, rumors);
        int size = MarkerOverlay.iconSize(projection);
        for (RumorCircle rumor : rumors) {
            if (rumor.dimension().equals(projection.dimension())) drawIcon(graphics, projection, rumor, size);
        }
    }

    @Override
    public List<Component> tooltip(MapProjection projection, int mouseX, int mouseY) {
        if (projection.compact()) return List.of();
        RumorCircle rumor = rumorAt(projection, mouseX, mouseY);
        if (rumor == null) return List.of();
        List<Component> lines = new ArrayList<>();
        lines.add(Rumor.label(rumor.label()));
        rumor.source().ifPresent(source -> lines.add(Component.translatable(source)));
        if (!rumor.owner().equals(Minecraft.getInstance().player.getUUID())) {
            lines.add(WanderersJournal.text("rumors.told_to", MarkerText.owner(rumor.owner())));
        }
        return lines;
    }

    @Override
    public void clearings(MapProjection projection, Clearings clearings) {
        if (hidden(projection)) return;
        int size = MarkerOverlay.iconSize(projection);
        for (RumorCircle rumor : ClientRumors.all()) {
            if (!rumor.dimension().equals(projection.dimension())) continue;
            float x = (float) projection.screenXNearest(rumor.x() + 0.5);
            float y = (float) projection.screenYNearest(rumor.z() + 0.5);
            clearings.around(x, y, size * CLEARING_SHARE);
            clearings.cutout(MarkerTypes.get(rumor.marker()).icon(), x - size / 2.0f, y - size / 2.0f, size, MarkerOverlay.unit(projection));
        }
    }

    private static boolean hidden(MapProjection projection) {
        return projection.kind() == MapKind.SCRAP || !projection.compact() && ClientMarkers.hidden();
    }

    private static void drawIcon(GuiGraphics graphics, MapProjection projection, RumorCircle rumor, int size) {
        double screenX = projection.screenXNearest(rumor.x() + 0.5);
        double screenY = projection.screenYNearest(rumor.z() + 0.5);
        int x = Mth.floor(screenX);
        int y = Mth.floor(screenY);
        if (x < projection.left() - size || x > projection.left() + projection.width() + size || y < projection.top() - size || y > projection.top() + projection.height() + size) {
            return;
        }
        graphics.pose().pushPose();
        JournalGui.translate(graphics, (float) (screenX - x), (float) (screenY - y));
        JournalSprites.icon(graphics, MarkerTypes.get(rumor.marker()).icon(), x - size / 2, y - size / 2, size);
        graphics.pose().popPose();
    }

    private static void drawCircles(GuiGraphics graphics, MapProjection projection, List<RumorCircle> rumors) {
        ColorMesh mesh = new ColorMesh(graphics);
        for (RumorCircle rumor : rumors) {
            if (rumor.dimension().equals(projection.dimension())) new Ring(mesh, projection, rumor).draw();
        }
        mesh.draw(graphics);
    }

    private static @Nullable RumorCircle rumorAt(MapProjection projection, double mouseX, double mouseY) {
        if (hidden(projection)) return null;
        int half = MarkerOverlay.iconSize(projection) / 2 + 1;
        RumorCircle found = null;
        for (RumorCircle rumor : ClientRumors.all()) {
            if (rumor.dimension().equals(projection.dimension()) && Math.abs(projection.screenXNearest(rumor.x() + 0.5) - mouseX) <= half && Math.abs(projection.screenYNearest(rumor.z() + 0.5) - mouseY) <= half) {
                found = rumor;
            }
        }
        return found;
    }

    private static final class Ring {

        private final ColorMesh mesh;
        private final MapProjection projection;
        private final int unit;
        private final double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        private final double centerX;
        private final double centerY;
        private final int radius;
        private final int[] octantX;
        private final int[] octantY;

        private Ring(ColorMesh mesh, MapProjection projection, RumorCircle rumor) {
            this.mesh = mesh;
            this.projection = projection;
            this.unit = MarkerOverlay.unit(projection);
            this.centerX = projection.screenXNearest(rumor.x() + 0.5);
            this.centerY = projection.screenYNearest(rumor.z() + 0.5);
            this.radius = Math.max(MarkerOverlay.iconSize(projection) / unit / 2 + ICON_MARGIN_PIXELS, (int) Math.round(rumor.radius() * projection.scale() / unit));
            int[] octantX = new int[radius + 1];
            int[] octantY = new int[radius + 1];
            int count = 0;
            int x = radius;
            int y = 0;
            int error = 1 - radius;
            while (x >= y) {
                octantX[count] = x;
                octantY[count] = y;
                count++;
                y++;
                if (error < 0) {
                    error += 2 * y + 1;
                } else {
                    x--;
                    error += 2 * (y - x) + 1;
                }
            }
            this.octantX = Arrays.copyOf(octantX, count);
            this.octantY = Arrays.copyOf(octantY, count);
        }

        private void draw() {
            if (!crossesView()) return;
            int count = octantX.length;
            double span = octantX[count - 1] == octantY[count - 1] ? count - 1 : count - 0.5;
            double stretch = Math.max(1.0, Math.ceil(span * 2.0 / DASH_PERIOD_PIXELS)) * DASH_PERIOD_PIXELS / 2.0 / span;
            for (int index = 0; index < count; index++) {
                double phase = (index * stretch + DASH_PIXELS / 2.0) % DASH_PERIOD_PIXELS;
                if (phase < DASH_PIXELS) octants(octantX[index], octantY[index]);
            }
        }

        private boolean crossesView() {
            double reach = (radius + 1) * unit;
            double left = projection.left() - centerX;
            double top = projection.top() - centerY;
            double right = left + projection.width();
            double bottom = top + projection.height();
            double nearestX = Math.clamp(0.0, left, right);
            double nearestY = Math.clamp(0.0, top, bottom);
            if (nearestX * nearestX + nearestY * nearestY > reach * reach) return false;
            double farX = Math.max(-left, right);
            double farY = Math.max(-top, bottom);
            double inner = (radius - 1) * unit;
            return farX * farX + farY * farY > inner * inner;
        }

        private void octants(int x, int y) {
            if (y == 0) {
                pixel(x, 0);
                pixel(0, x);
                pixel(-x, 0);
                pixel(0, -x);
                return;
            }
            pixel(x, y);
            pixel(-x, y);
            pixel(x, -y);
            pixel(-x, -y);
            if (x == y) return;
            pixel(y, x);
            pixel(-y, x);
            pixel(y, -x);
            pixel(-y, -x);
        }

        private void pixel(int x, int y) {
            float left = JournalLayout.snap(centerX + (x - 0.5) * unit, guiScale);
            float top = JournalLayout.snap(centerY + (y - 0.5) * unit, guiScale);
            if (left + unit < projection.left() || left > projection.left() + projection.width() || top + unit < projection.top() || top > projection.top() + projection.height()) {
                return;
            }
            mesh.vertex(left, top, CIRCLE_COLOR);
            mesh.vertex(left, top + unit, CIRCLE_COLOR);
            mesh.vertex(left + unit, top + unit, CIRCLE_COLOR);
            mesh.vertex(left + unit, top, CIRCLE_COLOR);
        }
    }
}
