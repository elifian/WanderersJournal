package dev.elifian.journal.common.client.marker;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapOverlay;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalLayout;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.MarkerText;
import dev.elifian.journal.common.client.marker.MarkerTypes.MarkerType;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.module.JournalModule;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;

public final class MarkerOverlay implements MapOverlay {

    private static final int COMPACT_SIZE = 8;
    private static final int ICON_UNITS = 12;
    private static final int HOVER_GROWTH = 2;
    private static final double DOUBLE_CLICK_DISTANCE = 4.0;
    static final long DOUBLE_CLICK_MILLIS = 300L;
    private static final int[] TITLE_BLOCKS = {4, 8, 16};
    static final int GLYPH_HEIGHT = 8;
    private static final float MIN_TITLE_PIXELS = 6.0f;
    private static final float MAX_TITLE_SHARE = 0.5f;
    private static final int NAME_GAP = 1;
    private static final int HOVERED_TITLE_ALPHA = 0xB0000000;

    private long lastClickTime;
    private double lastClickX;
    private double lastClickY;

    @Override
    public void render(GuiGraphics graphics, MapProjection projection, int mouseX, int mouseY, float partialTick) {
        if (projection.kind() == MapKind.SCRAP) return;
        boolean compact = projection.compact();
        if (!compact) MarkerEditor.track(projection);
        int size = iconSize(projection);
        Marker editing = MarkerEditor.editing();
        Marker hovered = compact || editing != null ? null : markerAt(projection, mouseX, mouseY);
        if (compact || !ClientMarkers.hidden()) draw(graphics, projection, ClientMarkers.all(), hovered, editing);
        if (editing != null && editing.dim().equals(projection.dimension())) {
            JournalSprites.shade(graphics, 1.0f, 1.0f, 1.0f, 0.65f + 0.35f * (float) Math.sin(Util.getMillis() / 150.0));
            if (!text(editing)) {
                drawIcon(graphics, projection, editing, size, true);
            } else {
                drawTitle(graphics, title(projection, editing, placeholder(editing)), editing.spaced(), editing.label().isEmpty() ? JournalPalette.INK_FADED : titleInk(editing, false));
            }
            JournalSprites.unshade(graphics);
        }
    }

    public static void draw(GuiGraphics graphics, MapProjection projection, Collection<Marker> markers, @Nullable Marker hovered, @Nullable Marker skipped) {
        int size = iconSize(projection);
        for (Marker marker : markers) {
            if (shown(marker, projection, skipped) && text(marker)) {
                drawTitle(graphics, title(projection, marker, marker.shownLabel()), marker.spaced(), titleInk(marker, marker == hovered));
            }
        }
        for (Marker marker : markers) {
            if (shown(marker, projection, skipped) && !text(marker)) {
                drawIcon(graphics, projection, marker, marker == hovered ? size + HOVER_GROWTH * unit(projection) : size, marker != hovered);
            }
        }
    }

    @Override
    public void clearings(MapProjection projection, Clearings clearings) {
        if (projection.kind() == MapKind.SCRAP) return;
        Marker editing = MarkerEditor.editing();
        if (projection.compact() || !ClientMarkers.hidden()) clear(clearings, projection, ClientMarkers.all(), editing);
        if (editing != null && editing.dim().equals(projection.dimension())) {
            clear(clearings, projection, editing, iconSize(projection));
        }
    }

    public static void clear(Clearings clearings, MapProjection projection, Collection<Marker> markers, @Nullable Marker skipped) {
        int size = iconSize(projection);
        for (Marker marker : markers) {
            if (shown(marker, projection, skipped)) clear(clearings, projection, marker, size);
        }
    }

    private static boolean shown(Marker marker, MapProjection projection, @Nullable Marker editing) {
        return marker.dim().equals(projection.dimension()) && (editing == null || !marker.id().equals(editing.id()));
    }

    @Override
    public List<Component> tooltip(MapProjection projection, int mouseX, int mouseY) {
        if (projection.compact() || ClientMarkers.hidden() || MarkerEditor.editing() != null) return List.of();
        Marker marker = markerAt(projection, mouseX, mouseY);
        if (marker == null) return List.of();
        List<Component> lines = new ArrayList<>();
        lines.add(MarkerText.name(marker));
        if (!marker.description().isEmpty()) lines.add(Component.literal(MarkerText.shortDescription(marker)));
        if (marker.owner().equals(Minecraft.getInstance().player.getUUID())) return lines;
        lines.add(marker.owner().equals(Marker.SERVER_OWNER) ? WanderersJournal.text("markers.placed_by_server") : WanderersJournal.text("markers.placed_by", MarkerText.owner(marker)));
        return lines;
    }

    @Override
    public boolean mouseClicked(MapProjection projection, double mouseX, double mouseY, int button) {
        if (projection.compact()) return false;
        Marker marker = ClientMarkers.hidden() ? null : markerAt(projection, mouseX, mouseY);
        if (marker != null) return clickMarker(marker, button);
        return button == InputConstants.MOUSE_BUTTON_LEFT && ClientModules.enabled(JournalModule.MARKERS) && doubleClick(projection, mouseX, mouseY);
    }

    private static boolean clickMarker(Marker marker, int button) {
        boolean markers = ClientModules.enabled(JournalModule.MARKERS);
        if (button == InputConstants.MOUSE_BUTTON_LEFT && markers) MarkerEditor.edit(marker);
        else if (button == InputConstants.MOUSE_BUTTON_RIGHT && markers && ClientMarkers.editable(marker)) {
            ClientMarkers.delete(marker);
            JournalSounds.delete();
        } else if (button == InputConstants.MOUSE_BUTTON_MIDDLE && ClientModules.enabled(JournalModule.TARGET)) {
            MarkerTarget.toggle(marker);
            JournalSounds.toggle();
        } else return false;
        return true;
    }

    private boolean doubleClick(MapProjection projection, double mouseX, double mouseY) {
        long now = Util.getMillis();
        boolean twice = now - lastClickTime <= DOUBLE_CLICK_MILLIS && Math.abs(mouseX - lastClickX) <= DOUBLE_CLICK_DISTANCE && Math.abs(mouseY - lastClickY) <= DOUBLE_CLICK_DISTANCE;
        lastClickTime = twice ? 0L : now;
        lastClickX = mouseX;
        lastClickY = mouseY;
        if (!twice) return false;
        MarkerEditor.open(projection.dimension(), (int) Math.round(projection.worldX(mouseX)), (int) Math.round(projection.worldZ(mouseY)));
        return true;
    }

    private static void drawIcon(GuiGraphics graphics, MapProjection projection, Marker marker, int size, boolean named) {
        double screenX = projection.screenXNearest(marker.x() + 0.5);
        double screenY = projection.screenYNearest(marker.z() + 0.5);
        int x = Mth.floor(screenX);
        int y = Mth.floor(screenY);
        if (offScreen(projection, x, y, size)) return;
        graphics.pose().pushPose();
        JournalGui.translate(graphics, (float) (screenX - x), (float) (screenY - y));
        MarkerArt.icon(graphics, MarkerTypes.get(marker.type()).icon(), marker.color(), x - size / 2, y - size / 2, size);
        graphics.pose().popPose();
        Lettering name = named ? name(projection, marker, size) : null;
        if (name == null) return;
        Font font = JournalFonts.font();
        name.begin(graphics);
        graphics.fill(name.left() - 1, name.top() - 1, name.left() + name.width() + 1, name.top() + name.height() + 1, JournalPalette.PAPER_VEIL);
        MarkerArt.lettering(graphics, font, name.text(), name.left(), name.top(), JournalPalette.INK, false);
//#if MC < 26.1
        graphics.flush();
//#endif
        graphics.pose().popPose();
    }

    private static int titleInk(Marker marker, boolean hovered) {
        if (marker.color().isEmpty()) return hovered ? JournalPalette.INK_SOFT : JournalPalette.INK;
        return (hovered ? HOVERED_TITLE_ALPHA : 0xFF000000) | marker.color().get();
    }

    private static void drawTitle(GuiGraphics graphics, @Nullable Lettering title, boolean spaced, int ink) {
        if (title == null) return;
        Font font = JournalFonts.font();
        title.begin(graphics);
        graphics.fill(title.left() - 1, title.top() - 1, title.left() + title.width() + 1, title.top() + title.height() + 1, JournalPalette.PAPER_VEIL);
        MarkerArt.lettering(graphics, font, title.text(), title.left(), title.top(), ink, spaced);
//#if MC < 26.1
        graphics.flush();
//#endif
        graphics.pose().popPose();
    }

    private static void clear(Clearings clearings, MapProjection projection, Marker marker, int size) {
        if (text(marker)) return;
        Lettering lettering = name(projection, marker, size);
        if (lettering != null && !offScreen(projection, (int) lettering.x(), (int) lettering.y(), Mth.ceil(Math.max(lettering.boxWidth(), lettering.boxHeight()) / 2.0f))) {
            clearings.rect(lettering.x(), lettering.y(), lettering.boxWidth(), lettering.boxHeight(), lettering.degrees());
        }
        float x = (float) projection.screenXNearest(marker.x() + 0.5);
        float y = (float) projection.screenYNearest(marker.z() + 0.5);
        clearings.cutout(MarkerTypes.get(marker.type()).icon(), x - size / 2.0f, y - size / 2.0f, size, unit(projection));
    }

    private static boolean offScreen(MapProjection projection, int x, int y, int margin) {
        return x < projection.left() - margin || x > projection.left() + projection.width() + margin || y < projection.top() - margin || y > projection.top() + projection.height() + margin;
    }

    private static @Nullable Marker markerAt(MapProjection projection, double mouseX, double mouseY) {
        int half = iconSize(projection) / 2 + 1;
        Marker icon = null;
        Marker title = null;
        for (Marker marker : ClientMarkers.all()) {
            if (!marker.dim().equals(projection.dimension())) continue;
            if (text(marker)) {
                Lettering lettering = title(projection, marker, marker.shownLabel());
                if (lettering != null && lettering.contains(mouseX, mouseY)) title = marker;
            } else if (Math.abs(projection.screenXNearest(marker.x() + 0.5) - mouseX) <= half && Math.abs(projection.screenYNearest(marker.z() + 0.5) - mouseY) <= half) icon = marker;
        }
        return icon != null ? icon : title;
    }

    private static boolean text(Marker marker) {
        return MarkerTypes.get(marker.type()).text();
    }

    private static String placeholder(Marker marker) {
        MarkerType type = MarkerTypes.get(marker.type());
        return marker.label().isEmpty() && type.text() ? type.name().getString() : marker.shownLabel();
    }

    private static @Nullable Lettering title(MapProjection projection, Marker marker, String text) {
        if (text.isEmpty() || projection.compact()) return null;
        float height = Math.clamp(TITLE_BLOCKS[marker.size()] * (float) projection.scale(), MIN_TITLE_PIXELS, Math.max(MIN_TITLE_PIXELS, projection.height() * MAX_TITLE_SHARE));
        double pixel = Minecraft.getInstance().getWindow().getGuiScale();
        float scale = JournalLayout.wholePixels(height / GLYPH_HEIGHT, pixel);
        int width = MarkerArt.letteringWidth(JournalFonts.font(), text, marker.spaced());
        return new Lettering(text, JournalLayout.snap(projection.screenXNearest(marker.x() + 0.5), pixel), JournalLayout.snap(projection.screenYNearest(marker.z() + 0.5), pixel), scale, width, marker.angle() * Marker.ANGLE_STEP_DEGREES);
    }

    private static @Nullable Lettering name(MapProjection projection, Marker marker, int size) {
        if (!MarkerClientSettings.alwaysShowNames || projection.compact() || marker.label().isEmpty()) return null;
        double pixel = Minecraft.getInstance().getWindow().getGuiScale();
        int scale = unit(projection);
        String label = marker.shownLabel();
        int width = MarkerArt.letteringWidth(JournalFonts.font(), label, false);
        float y = (float) projection.screenYNearest(marker.z() + 0.5) + size / 2.0f + (NAME_GAP + 1 + GLYPH_HEIGHT / 2.0f) * scale;
        return new Lettering(label, JournalLayout.snap(projection.screenXNearest(marker.x() + 0.5), pixel), JournalLayout.snap(y, pixel), scale, width, 0.0f);
    }

    public static int iconSize(MapProjection projection) {
        return projection.compact() ? COMPACT_SIZE : ICON_UNITS * unit(projection);
    }

    public static int unit(MapProjection projection) {
        return projection.compact() ? 1 : JournalGui.scale();
    }

    private record Lettering(String text, float x, float y, float scale, int width, float degrees) {

        int height() {
            return GLYPH_HEIGHT;
        }

        int left() {
            return -width / 2;
        }

        int top() {
            return -GLYPH_HEIGHT / 2;
        }

        float boxWidth() {
            return (width + 2) * scale;
        }

        float boxHeight() {
            return (GLYPH_HEIGHT + 2) * scale;
        }

        void begin(GuiGraphics graphics) {
            graphics.pose().pushPose();
            JournalGui.translate(graphics, x, y);
            JournalGui.rotate(graphics, degrees);
            JournalGui.scale(graphics, scale, scale);
        }

        boolean contains(double mouseX, double mouseY) {
            float radians = degrees * Mth.DEG_TO_RAD;
            double dx = mouseX - x;
            double dy = mouseY - y;
            double along = dx * Mth.cos(radians) + dy * Mth.sin(radians);
            double across = dy * Mth.cos(radians) - dx * Mth.sin(radians);
            return Math.abs(along) <= boxWidth() / 2.0f && Math.abs(across) <= boxHeight() / 2.0f;
        }
    }
}
