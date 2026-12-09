package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.api.JournalSection;
import dev.elifian.journal.common.api.SectionLayout;
import dev.elifian.journal.common.api.TabEdge;
import dev.elifian.journal.common.api.TabShape;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.marker.ClientMarkers;
import dev.elifian.journal.common.client.marker.MarkerArt;
import dev.elifian.journal.common.client.marker.MarkerEditor;
import dev.elifian.journal.common.client.marker.MarkerTarget;
import dev.elifian.journal.common.client.marker.MarkerTypes;
import dev.elifian.journal.common.client.marker.MarkerTypes.MarkerType;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerRules;
import dev.elifian.journal.common.module.JournalModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class MarkersSection implements JournalSection {

    public static final ResourceLocation ID = WanderersJournal.id("markers");

    private static final int CONTROL_HEIGHT = 14;
    private static final int CONTROL_GAP = 3;
    private static final int ROW_PITCH = 26;
    private static final int ROW_FRAME = 24;
    private static final int ROW_ICON = JournalSprites.ICON_SIZE + 2 * JournalSprites.ICON_PADDING;
    private static final int FOOTER = 12;
    private static final int BIG_ICON = 32;
    private static final int TITLE_OVERHANG = 6;
    private static final float DIM_SHADE = 0.5f;
    private static final String ELLIPSIS = "...";
    private static final Comparator<Ranked> ORDER = Comparator.comparingInt(Ranked::group).thenComparingDouble(Ranked::distance).thenComparing(Ranked::name);

    private @Nullable SearchField query;
    private Sort sort = Sort.DISTANCE;
    private boolean allDimensions;
    private boolean compass;
    private @Nullable UUID selected;
    private @Nullable UUID focus;
    private @Nullable Component tip;
    private int shownPage;

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component title() {
        return WanderersJournal.text("section.markers");
    }

    @Override
    public boolean shown() {
        return ClientModules.enabled(JournalModule.MARKERS);
    }

    @Override
    public TabShape tab() {
        return TabShape.NOTCH;
    }

    @Override
    public ResourceLocation icon() {
        return JournalSprites.tabIcon("markers");
    }

    @Override
    public TabEdge tabEdge() {
        return TabEdge.LEFT;
    }

    @Override
    public SectionLayout layout() {
        return SectionLayout.SPREAD;
    }

    @Override
    public int pages() {
        return 2 * pageCount(shownCount(), rowsPerPage(spread().left()));
    }

    public void setCompass(boolean present) {
        compass = present;
    }

    public void focus(UUID marker) {
        focus = marker;
    }

    @Override
    public void open(int left, int top, int width, int height) {
        if (query == null) query = new SearchField(WanderersJournal.text("markers.search"));
        query.unfocus();
        if (!compass && sort == Sort.DISTANCE) sort = Sort.NAME;
        if (focus == null) return;
        query.clear();
        allDimensions = true;
        selected = focus;
    }

    @Override
    public void close() {
        if (query != null) query.unfocus();
        focus = null;
    }

    @Override
    public void render(GuiGraphics graphics, int page, int mouseX, int mouseY, float partialTick) {
        JournalLayout layout = JournalGui.layout();
        Font font = JournalFonts.font();
        Spread spread = spread();
        List<Marker> list = view();
        ResourceKey<Level> here = Minecraft.getInstance().player.level().dimension();
        int rows = rowsPerPage(spread.left());
        int listPage = Math.clamp(page / 2, 0, pageCount(list.size(), rows) - 1);
        int ax = Mth.floor(layout.artX(mouseX));
        int ay = Mth.floor(layout.artY(mouseY));
        shownPage = listPage;
        layout.begin(graphics);
        Component shownTip = JournalGui.controls().styled(ButtonStyle.STILL,
                () -> renderSpread(graphics, font, spread, list, here, listPage, rows, ax, ay, partialTick));
        layout.end(graphics);
        if (shownTip != null && MarkerEditor.editing() == null) {
            JournalTooltip.render(graphics, font, shownTip, mouseX, mouseY);
        }
    }

    private @Nullable Component renderSpread(GuiGraphics graphics, Font font, Spread spread, List<Marker> list, ResourceKey<Level> here, int listPage, int rows, int ax, int ay, float partialTick) {
        tip = null;
        boolean pinsFull = ClientMarkers.pinsFull();
        renderControls(graphics, font, spread.left(), ax, ay, partialTick);
        if (list.isEmpty()) {
            renderWrapped(graphics, font, WanderersJournal.text("markers.empty"), spread.left().x(), listTop(spread.left()) + 4, spread.left().width());
        }
        for (int i = 0; i < rows && listPage * rows + i < list.size(); i++) {
            renderRow(graphics, font, rowArea(spread.left(), i), list.get(listPage * rows + i), here, pinsFull);
        }
        JournalGui.layout().drawPageNumber(graphics, font, listPage + 1, spread.left().x() + spread.left().width() / 2, JournalPalette.INK_FADED);
        renderDetails(graphics, font, spread.right(), selected == null ? null : ClientMarkers.get(selected), here, pinsFull);
        return tip;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || query == null) return false;
        JournalLayout layout = JournalGui.layout();
        return query.mouseClicked(layout.artX(mouseX), layout.artY(mouseY), button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return query != null && query.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return query != null && query.charTyped(codePoint, modifiers);
    }

    private void togglePin(Marker marker) {
        boolean pinned = ClientMarkers.isPinned(marker.id());
        if (!pinned && ClientMarkers.pinsFull()) return;
        ClientMarkers.setPinned(marker.id(), !pinned);
        JournalSounds.toggle();
    }

    private void renderControls(GuiGraphics graphics, Font font, Area page, int ax, int ay, float partialTick) {
        JournalControls controls = JournalGui.controls();
        query.render(graphics, searchArea(page), ax, ay, partialTick);
        Area sortArea = sortButton(page);
        Area dimensionArea = dimensionButton(page);
        JournalButton sortButton = controls.artButton(graphics, sortArea, this::nextSortOrder);
        JournalButton dimensionButton = controls.artButton(graphics, dimensionArea, this::toggleDimensions);
        sortButton.draw(graphics, JournalIcon.SORT.framed());
        dimensionButton.draw(graphics, (allDimensions ? JournalIcon.DIMENSION_ALL : JournalIcon.DIMENSION_CURRENT).framed());
        if (sortButton.hovered()) tip = WanderersJournal.text("markers.sort", sort.label());
        if (dimensionButton.hovered()) {
            tip = WanderersJournal.text(allDimensions ? "markers.dimension.all" : "markers.dimension.current");
        }
    }

    private void nextSortOrder() {
        sort = nextSort();
        JournalSounds.toggle();
    }

    private void toggleDimensions() {
        allDimensions = !allDimensions;
        JournalSounds.toggle();
    }

    private void select(Marker marker) {
        selected = marker.id();
        JournalSounds.select();
    }

    private void renderRow(GuiGraphics graphics, Font font, Area row, Marker marker, ResourceKey<Level> here, boolean pinsFull) {
        JournalControls controls = JournalGui.controls();
        boolean dimmed = !marker.dim().equals(here);
        MarkerType type = MarkerTypes.get(marker.type());
        Area pin = rowPin(row);
        boolean pinned = ClientMarkers.isPinned(marker.id());
        boolean available = pinned || !pinsFull;
        boolean rowHovered = controls.button(graphics, row, () -> select(marker));
        JournalButton pinButton = controls.artButton(graphics, pin, available, pinned, () -> togglePin(marker));
        ButtonStyle.drawFrame(graphics, row, marker.id().equals(selected), rowHovered || pinButton.hovered());
        if (dimmed) JournalSprites.shade(graphics, DIM_SHADE);
        Area iconArea = new Area(row.x() + 2, row.y() + (row.height() - ROW_ICON) / 2, ROW_ICON, ROW_ICON);
        if (type.icon() == null) MarkerArt.textGlyph(graphics, iconArea, MarkerArt.letteringColour(marker.color()));
        else MarkerArt.centeredIcon(graphics, type.icon(), marker.color(), iconArea);
        if (dimmed) JournalSprites.unshade(graphics);
        int textLeft = row.x() + ROW_ICON + 6;
        int textWidth = pin.x() - 3 - textLeft;
        graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(MarkerText.name(marker), textWidth)), textLeft, row.y() + 3, dimmed ? JournalPalette.INK_FADED : JournalPalette.INK, false);
        Component sub = dimmed ? MarkerText.dimension(marker.dim()) : compass ? WanderersJournal.text("markers.distance", type.name(), (int) Math.sqrt(MarkerTarget.distanceSquared(Minecraft.getInstance().player, marker))) : type.name();
        graphics.drawString(font, Language.getInstance().getVisualOrder(font.substrByWidth(sub, textWidth)), textLeft, row.y() + 13, JournalPalette.INK_FADED, false);
        pinButton.draw(graphics, MarkerArt::pin);
        if (pinButton.hovered()) {
            tip = Component.translatable(available ? "journal.wanderers_journal.markers.pin" : "marker.wanderers_journal.popup.pin_full", MarkerRules.MAX_PINS);
        }
    }

    private void renderDetails(GuiGraphics graphics, Font font, Area page, @Nullable Marker marker, ResourceKey<Level> here, boolean pinsFull) {
        if (marker == null) {
            renderWrapped(graphics, font, WanderersJournal.text("markers.select"), page.x(), page.y() + 40, page.width());
            return;
        }
        MarkerType type = MarkerTypes.get(marker.type());
        Area iconArea = new Area(page.x() + (page.width() - BIG_ICON) / 2, page.y() + 4, BIG_ICON, BIG_ICON);
        if (type.icon() == null) MarkerArt.textGlyph(graphics, iconArea, MarkerArt.letteringColour(marker.color()));
        else MarkerArt.icon(graphics, type.icon(), marker.color(), iconArea.x(), iconArea.y(), BIG_ICON);
        int y = page.y() + BIG_ICON + 10;
        List<FormattedCharSequence> title = font.split(MarkerText.name(marker), page.width());
        int titleWidth = 0;
        for (int i = 0; i < Math.min(2, title.size()); i++) {
            FormattedCharSequence line = title.get(i);
            graphics.drawString(font, line, page.x() + (page.width() - font.width(line)) / 2, y, JournalPalette.INK, false);
            titleWidth = Math.max(titleWidth, font.width(line));
            y += font.lineHeight;
        }
        int underlineWidth = Math.min(page.width(), titleWidth + 2 * TITLE_OVERHANG);
        MarkerArt.underline(graphics, page.x() + (page.width() - underlineWidth) / 2, y + 1, underlineWidth, false);
        y += 9;
        y = detail(graphics, font, page, y, "type", type.name());
        y = detail(graphics, font, page, y, "dimension", MarkerText.dimension(marker.dim()));
        y = detail(graphics, font, page, y, "owner", MarkerText.owner(marker));
        y = detail(graphics, font, page, y, "visibility", Component.translatable("marker.wanderers_journal.visibility." + marker.visibility().getSerializedName()));
        if (compass) {
            y = detail(graphics, font, page, y, "coordinates", Component.literal(marker.x() + ", " + marker.z()));
        }
        renderDescription(graphics, font, page, y + 3, pinRow(page).y() - 3, marker.description());
        boolean pinned = ClientMarkers.isPinned(marker.id());
        boolean available = pinned || !pinsFull;
        Area pin = pinRow(page);
        JournalButton pinButton = JournalGui.controls().artButton(graphics, pin, available, pinned, () -> togglePin(marker));
        pinButton.at(new Area(pin.x(), pin.y(), JournalIcon.SIZE, JournalIcon.SIZE)).draw(graphics, MarkerArt::pin);
        graphics.drawString(font, Component.translatable("marker.wanderers_journal.popup.pin"), pin.x() + JournalIcon.SIZE + 4, pin.y() + (JournalIcon.SIZE - font.lineHeight) / 2 + 1, available ? JournalPalette.INK : JournalPalette.INK_FADED, false);
        if (!available && pinButton.hovered()) {
            tip = Component.translatable("marker.wanderers_journal.popup.pin_full", MarkerRules.MAX_PINS);
        }
        boolean sameDimension = marker.dim().equals(here);
        actionButton(JournalIcon.SHOW_ON_MAP, graphics, showButton(page), WanderersJournal.text(sameDimension ? "markers.show" : "markers.show_other"), sameDimension,
                () -> showOnMap(marker));
        if (ClientModules.enabled(JournalModule.TARGET)) targetToggle(graphics, targetButton(page), marker, here);
        actionButton(JournalIcon.EDIT, graphics, editButton(page), WanderersJournal.text("markers.edit"), ClientMarkers.editable(marker),
                () -> MarkerEditor.editDetached(marker, page));
    }

    private static void showOnMap(Marker marker) {
        JournalSounds.click();
        JournalScreen.revealOnMap(marker);
    }

    private int detail(GuiGraphics graphics, Font font, Area page, int y, String key, Component value) {
        FormattedCharSequence line = font.split(WanderersJournal.text("markers.detail." + key, value.copy().withColor(JournalPalette.INK)), page.width()).getFirst();
        graphics.drawString(font, line, page.x(), y, JournalPalette.INK_SOFT, false);
        return y + font.lineHeight + 3;
    }

    private static void renderDescription(GuiGraphics graphics, Font font, Area page, int top, int bottom, String description) {
        List<FormattedText> lines = font.getSplitter().splitLines(description, page.width(), Style.EMPTY);
        int shown = Math.min(lines.size(), (bottom - top) / font.lineHeight);
        for (int i = 0; i < shown; i++) {
            String line = lines.get(i).getString();
            if (i == shown - 1 && shown < lines.size()) {
                line = font.plainSubstrByWidth(line, page.width() - font.width(ELLIPSIS)) + ELLIPSIS;
            }
            graphics.drawString(font, line, page.x(), top + i * font.lineHeight, JournalPalette.INK_SOFT, false);
        }
    }

    private void actionButton(JournalIcon icon, GuiGraphics graphics, Area area, Component text, boolean enabled, Runnable press) {
        JournalButton button = JournalGui.controls().artButton(graphics, area, enabled, false, press);
        button.draw(graphics, icon.framed());
        if (button.hovered()) tip = text;
    }

    private void targetToggle(GuiGraphics graphics, Area area, Marker marker, ResourceKey<Level> here) {
        JournalButton button = JournalGui.controls().artButton(graphics, area, true, MarkerTarget.is(marker.id()),
                () -> toggleTarget(marker));
        button.draw(graphics, JournalIcon.TARGET.glyph());
        if (button.hovered()) tip = MarkerTarget.toggleText(marker, here);
    }

    private static void toggleTarget(Marker marker) {
        MarkerTarget.toggle(marker);
        JournalSounds.toggle();
    }

    private void renderWrapped(GuiGraphics graphics, Font font, Component text, int x, int y, int width) {
        for (FormattedCharSequence line : font.split(text, width)) {
            graphics.drawString(font, line, x, y, JournalPalette.INK_FADED, false);
            y += font.lineHeight;
        }
    }

    private List<Marker> view() {
        LocalPlayer player = Minecraft.getInstance().player;
        ResourceKey<Level> here = player.level().dimension();
        String needle = needle();
        List<Ranked> ranked = new ArrayList<>();
        for (Marker marker : ClientMarkers.all()) {
            if (!matches(marker, here, needle)) continue;
            int group = (marker.id().equals(focus) ? 0 : 2) + (marker.dim().equals(here) ? 0 : 1);
            double distance = sort == Sort.DISTANCE ? MarkerTarget.distanceSquared(player, marker) : 0.0;
            String name = sort == Sort.NAME ? MarkerText.name(marker).getString().toLowerCase(Locale.ROOT) : "";
            ranked.add(new Ranked(marker, group, distance, name));
        }
        if (sort == Sort.NEWEST) Collections.reverse(ranked);
        ranked.sort(ORDER);
        List<Marker> list = new ArrayList<>(ranked.size());
        for (Ranked entry : ranked) list.add(entry.marker());
        return list;
    }

    private int shownCount() {
        ResourceKey<Level> here = Minecraft.getInstance().player.level().dimension();
        String needle = needle();
        int count = 0;
        for (Marker marker : ClientMarkers.all()) if (matches(marker, here, needle)) count++;
        return count;
    }

    private String needle() {
        return query == null ? "" : query.value().trim().toLowerCase(Locale.ROOT);
    }

    private boolean matches(Marker marker, ResourceKey<Level> here, String needle) {
        if (!allDimensions && !marker.dim().equals(here)) return false;
        return needle.isEmpty() || mentions(MarkerText.name(marker), needle) || mentions(MarkerTypes.get(marker.type()).name(), needle);
    }

    private static boolean mentions(Component text, String needle) {
        return text.getString().toLowerCase(Locale.ROOT).contains(needle);
    }

    private Sort nextSort() {
        List<Sort> options = compass ? List.of(Sort.DISTANCE, Sort.NAME, Sort.NEWEST) : List.of(Sort.NAME, Sort.NEWEST);
        return options.get((options.indexOf(sort) + 1) % options.size());
    }

    private static int pageCount(int entries, int rows) {
        return Math.max(1, Mth.positiveCeilDiv(entries, rows));
    }

    private static Spread spread() {
        return Spread.of(JournalGui.layout().contentArt(SectionLayout.SPREAD));
    }

    private static int listTop(Area page) {
        return page.y() + CONTROL_HEIGHT + CONTROL_GAP + 4;
    }

    private static int rowsPerPage(Area page) {
        return Math.max(1, (page.bottom() - FOOTER - listTop(page)) / ROW_PITCH);
    }

    private static Area rowArea(Area page, int index) {
        return new Area(page.x(), listTop(page) + index * ROW_PITCH, page.width(), ROW_FRAME);
    }

    private static Area rowPin(Area row) {
        return new Area(row.right() - MarkerArt.CHECKBOX - 2, row.y() + (row.height() - MarkerArt.CHECKBOX) / 2, MarkerArt.CHECKBOX, MarkerArt.CHECKBOX);
    }

    private static Area searchArea(Area page) {
        return new Area(page.x(), page.y(), sortButton(page).x() - CONTROL_GAP - page.x(), CONTROL_HEIGHT);
    }

    private static Area sortButton(Area page) {
        return new Area(dimensionButton(page).x() - CONTROL_GAP - JournalIcon.SIZE, page.y(), JournalIcon.SIZE, CONTROL_HEIGHT);
    }

    private static Area dimensionButton(Area page) {
        return new Area(page.right() - JournalIcon.SIZE, page.y(), JournalIcon.SIZE, CONTROL_HEIGHT);
    }

    private static Area showButton(Area page) {
        return new Area(page.x() + (page.width() - JournalIcon.SIZE) / 2, page.bottom() - JournalIcon.SIZE, JournalIcon.SIZE, JournalIcon.SIZE);
    }

    private static Area targetButton(Area page) {
        return new Area(showButton(page).x() - CONTROL_GAP - JournalIcon.SIZE, page.bottom() - JournalIcon.SIZE, JournalIcon.SIZE, JournalIcon.SIZE);
    }

    private static Area editButton(Area page) {
        return new Area(showButton(page).right() + CONTROL_GAP, page.bottom() - JournalIcon.SIZE, JournalIcon.SIZE, JournalIcon.SIZE);
    }

    private static Area pinRow(Area page) {
        return new Area(page.x(), page.bottom() - JournalIcon.SIZE - 2 * CONTROL_GAP - MarkerArt.CHECKBOX - 3, page.width(), MarkerArt.CHECKBOX);
    }

    private record Ranked(Marker marker, int group, double distance, String name) {
    }

    private enum Sort {
        DISTANCE,
        NAME,
        NEWEST;

        Component label() {
            return WanderersJournal.text("markers.sort." + name().toLowerCase(Locale.ROOT));
        }
    }
}
