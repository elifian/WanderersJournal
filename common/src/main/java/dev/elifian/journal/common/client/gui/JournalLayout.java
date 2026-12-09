package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.Window;
import dev.elifian.journal.common.api.JournalSection;
import dev.elifian.journal.common.api.SectionLayout;
import dev.elifian.journal.common.api.TabEdge;
import dev.elifian.journal.common.api.TabShape;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class JournalLayout {

    public static final int TAB_STEP = 22;
    public static final int SECTION_TABS_TOP = 20;
    private static final int EDGE_TABS_START = 20;
    public static final int[] LEFT_TAB_TOPS = {8, 30, 52, 74, 156, 178, 200, 222};
    public static final int SHEET_INSET_LEFT = 4;
    public static final int SHEET_INSET_TOP = 6;
    public static final int SHEET_INSET_RIGHT = 6;
    public static final int SHEET_INSET_BOTTOM = 11;
    public static final int SPREAD_LEFT = 22;
    public static final int SPREAD_TOP = 12;
    public static final int SPREAD_RIGHT = 29;
    public static final int SPREAD_HEIGHT = 190;
    public static final int PAGE_BUTTONS_TOP = 222;
    public static final int PAGE_BUTTONS_OFFSET = 28;
    private static final int PAGE_NUMBER_CAP_HEIGHT = 7;
    private static final int LEAF_TOP = 6;
    private static final int LEAF_BOTTOM = 239;
    public static final int MARGIN = 4;
    private static final int WHOLE_PIXELS_FROM = 3;

    private final JournalArt art;
    private final double pixel;
    private final double windowX;
    private final double windowY;
    private final double unit;
    private final double originX;
    private final double originY;

    private JournalLayout(JournalArt art, double pixel, double windowX, double windowY, double gui) {
        this.art = art;
        this.pixel = pixel;
        this.windowX = windowX;
        this.windowY = windowY;
        this.unit = pixel / gui;
        this.originX = windowX / gui;
        this.originY = windowY / gui;
    }

    public static JournalLayout fit(JournalArt art, List<JournalSection> sections) {
        Window window = Minecraft.getInstance().getWindow();
        int tabOut = JournalTab.ACTIVE_PULL;
        int mirrorSum = art.mirrorSum();
        int roundX = TabShape.of(TabShape.ROUND.id()).offsetX();
        int left = Math.min(roundX, JournalTab.leftX(TabShape.of(TabShape.NOTCH.id()))) - tabOut;
        int right = mirrorSum - roundX + tabOut;
        int reach = art.paperLeft() - left;
        int sideTabs = (int) sections.stream().filter(section -> section.tabEdge() == TabEdge.RIGHT).count();
        int bottom = Math.max(art.compass().y() + art.compass().height(), SECTION_TABS_TOP + sideTabs * TAB_STEP);
        if (sections.stream().anyMatch(section -> section.tabEdge() == TabEdge.BOTTOM)) {
            bottom = Math.max(bottom, art.cover().bottom() - LEAF_TOP + reach);
        }
        int top = art.sheet().y();
        if (sections.stream().anyMatch(section -> section.tabEdge() == TabEdge.TOP)) {
            top = Math.min(top, art.cover().y() + LEAF_TOP - reach);
        }
        Area bounds = new Area(left, top, right - left, bottom - top).union(art.cover()).union(art.sheet());
        double fit = Math.min(window.getWidth() / (double) (bounds.width() + 2 * MARGIN), window.getHeight() / (double) (bounds.height() + 2 * MARGIN));
        double pixel = fit >= WHOLE_PIXELS_FROM ? Math.floor(fit) : Math.max(1.0, fit);
        double windowX = (window.getWidth() - bounds.width() * pixel) / 2 - bounds.x() * pixel;
        double windowY = (window.getHeight() - bounds.height() * pixel) / 2 - bounds.y() * pixel;
        return new JournalLayout(art, pixel, windowX, windowY, window.getGuiScale());
    }

    public static float snap(double screen, double guiScale) {
        return (float) (Math.round(screen * guiScale) / guiScale);
    }

    public static float wholePixels(double size, double guiScale) {
        return (float) (Math.max(1L, Math.round(size * guiScale)) / guiScale);
    }

    public int tabAlong(TabEdge edge, int slot) {
        if (edge == TabEdge.LEFT) return LEFT_TAB_TOPS[slot];
        int start = edge == TabEdge.RIGHT ? SECTION_TABS_TOP : art.paperLeft() + EDGE_TABS_START;
        return start + slot * TAB_STEP;
    }

    public int scale() {
        return Math.max(1, (int) Math.round(unit));
    }

    public double unit() {
        return unit;
    }

    public double artX(double screenX) {
        return (screenX - originX) / unit;
    }

    public double artY(double screenY) {
        return (screenY - originY) / unit;
    }

    public Area toScreen(Area artArea) {
        int x = (int) Math.round(originX + artArea.x() * unit);
        int y = (int) Math.round(originY + artArea.y() * unit);
        int right = (int) Math.round(originX + artArea.right() * unit);
        int bottom = (int) Math.round(originY + artArea.bottom() * unit);
        return new Area(x, y, right - x, bottom - y);
    }

    public void begin(GuiGraphics graphics) {
        graphics.pose().pushPose();
        JournalGui.translate(graphics, (float) originX, (float) originY);
        JournalGui.scale(graphics, (float) unit, (float) unit);
    }

    public void end(GuiGraphics graphics) {
        graphics.pose().popPose();
    }

    public Area contentArt(SectionLayout layout) {
        return switch (layout) {
            case WIDE -> wideContent();
            case SPREAD -> spreadContent();
        };
    }

    public Area content(SectionLayout layout) {
        return toScreen(contentArt(layout));
    }

    public Area previousButtonArt() {
        return pageButton(spineX() - PAGE_BUTTONS_OFFSET - PageArrow.WIDTH);
    }

    public Area nextButtonArt() {
        return pageButton(spineX() + PAGE_BUTTONS_OFFSET);
    }

    public int pageNumberY() {
        return art.cover().y() + PAGE_BUTTONS_TOP + (PageArrow.HEIGHT - PAGE_NUMBER_CAP_HEIGHT) / 2;
    }

    public void drawPageNumber(GuiGraphics graphics, Font font, int number, int centerX, int colour) {
        String text = Integer.toString(number);
        graphics.drawString(font, text, centerX - font.width(text) / 2, pageNumberY(), colour, false);
    }

    public int mirrorX(int x, int width) {
        return art.mirrorSum() - x - width;
    }

    public int spineX() {
        Area cover = art.cover();
        return cover.x() + (SPREAD_LEFT + cover.width() - SPREAD_RIGHT) / 2;
    }

    public Area leafArt() {
        Area cover = art.cover();
        return new Area(art.paperLeft(), cover.y() + LEAF_TOP, art.paperRight() - art.paperLeft(), LEAF_BOTTOM - LEAF_TOP);
    }

    public Area toWindow(Area artArea) {
        int x = (int) Math.round(windowX + artArea.x() * pixel);
        int y = (int) Math.round(windowY + artArea.y() * pixel);
        return new Area(x, y, (int) Math.round(windowX + artArea.right() * pixel) - x, (int) Math.round(windowY + artArea.bottom() * pixel) - y);
    }

    private Area pageButton(int artX) {
        return new Area(artX, art.cover().y() + PAGE_BUTTONS_TOP, PageArrow.WIDTH, PageArrow.HEIGHT);
    }

    private Area wideContent() {
        Area sheet = art.sheet();
        return new Area(sheet.x() + SHEET_INSET_LEFT, sheet.y() + SHEET_INSET_TOP, sheet.width() - SHEET_INSET_LEFT - SHEET_INSET_RIGHT, sheet.height() - SHEET_INSET_TOP - SHEET_INSET_BOTTOM);
    }

    private Area spreadContent() {
        Area cover = art.cover();
        return new Area(cover.x() + SPREAD_LEFT, cover.y() + SPREAD_TOP, cover.width() - SPREAD_LEFT - SPREAD_RIGHT, SPREAD_HEIGHT);
    }
}
