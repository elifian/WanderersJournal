package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.api.JournalSection;
import dev.elifian.journal.common.api.SectionLayout;
import dev.elifian.journal.common.api.TabShape;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.catalog.CatalogQuery;
import dev.elifian.journal.common.client.catalog.CatalogSort;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryArt;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryPage;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryPortraits;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryTip;
import dev.elifian.journal.common.client.gui.photo.PhotoPeel;
import dev.elifian.journal.common.client.gui.photo.PhotoTray;
import dev.elifian.journal.common.client.marker.MarkerArt;
import dev.elifian.journal.common.client.photo.ClientPhotos;
import dev.elifian.journal.common.config.ChoiceSetting;
import dev.elifian.journal.common.config.Toggle;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

abstract class CatalogSection<E, C> implements JournalSection {

    private static final int CONTROL_HEIGHT = 14;
    private static final int TITLE_HEIGHT = 14;
    private static final int LIST_GAP = 6;
    private static final int CELL = 24;
    private static final int CELL_PITCH = 27;
    private static final int AVATAR_INSET = 2;
    static final int NOTE_GAP = 6;
    private static final int HINT_LINES = 4;
    private static final int CHAPTER_PAD = 2;
    private static final int SEGMENT_GAP = 1;
    private static final int PAGE_NUMBER_GAP = 4;
    private static final int OPTION_ROW = MarkerArt.CHECKBOX + 3;
    private static final int LABEL_GAP = 4;
    private static final int SUMMARY_PAGE = 0;
    private static final int HEADER_PAGE = 1;

    final BestiaryTip tip = new BestiaryTip();
    final PhotoPeel peel = new PhotoPeel();
    private final BestiaryPortraits portraits = new BestiaryPortraits();
    private final PhotoTray tray = new PhotoTray(peel);
    private final List<BestiaryPage.Sketch> sketches = new ArrayList<>();
    private final String prefix;
    private final List<Component> searchHelp;
    private @Nullable SearchField query;
    private boolean trayOnRight;
    private int shownPage;
    private @Nullable C chapter;
    private Album<E> album = new Album<>(List.of(), 0);
    private @Nullable ResourceLocation toReveal;
    private @Nullable AlbumKey<C> albumKey;

    CatalogSection(String prefix) {
        this.prefix = prefix;
        searchHelp = Stream.of("name", "mod", "tag", "description", "exclude", "either").<Component>map(term -> text("search_help." + term)).toList();
    }

    record ChapterRow<C>(C key, Component name, int found, int total) {
    }

    abstract int revision();

    abstract List<E> found();

    abstract List<E> missing();

    abstract List<ChapterRow<C>> chapters();

    abstract ResourceLocation hatchChapter(C chapter);

    @Nullable ResourceLocation hatchDimension(C chapter) {
        return null;
    }

    abstract boolean inChapter(E entry, C chapter);

    abstract ChoiceSetting<? extends CatalogSort<E>> sort();

    abstract Toggle hideUnknown();

    abstract CatalogQuery.Facets<E> facets();

    abstract ResourceLocation key(E entry);

    abstract Component name(E entry);

    abstract Optional<BestiaryPage.Sketch> sketch(E entry, Area area, boolean known);

    abstract void renderEntry(GuiGraphics graphics, Font font, Area page, E entry, int ax, int ay, List<BestiaryPage.Sketch> sketches);

    abstract ItemStack photo(E entry);

    abstract void detach(ResourceLocation key);

    abstract PhotoTray.Target photosOf(E entry);

    abstract PhotoTray.Target anyPhotos();

    final MutableComponent text(String key, Object... args) {
        return WanderersJournal.text(prefix + "." + key, args);
    }

    @Override
    public TabShape tab() {
        return TabShape.STRAIGHT;
    }

    @Override
    public ResourceLocation icon() {
        return JournalSprites.tabIcon(prefix);
    }

    @Override
    public SectionLayout layout() {
        return SectionLayout.SPREAD;
    }

    @Override
    public boolean hidesCompass() {
        return true;
    }

    @Override
    public int pages() {
        return contentPages() + album().known();
    }

    @Override
    public void open(int left, int top, int width, int height) {
        tray.close();
        if (query == null) query = new SearchField(text("search"));
        query.unfocus();
    }

    @Override
    public void close() {
        tray.close();
        if (query != null) query.unfocus();
        toReveal = null;
    }

    @Override
    public void render(GuiGraphics graphics, int page, int mouseX, int mouseY, float partialTick) {
        JournalLayout layout = JournalGui.layout();
        Font font = JournalFonts.font();
        Spread spread = spread();
        int ax = Mth.floor(layout.artX(mouseX));
        int ay = Mth.floor(layout.artY(mouseY));
        shownPage = page;
        if (toReveal != null) revealAttached();
        if (tray.isOpen() && tray.anchor() != page) tray.close();
        tip.clear();
        portraits.beginFrame();
        sketches.clear();
        layout.begin(graphics);
        boolean covering = tray.isOpen();
        if (!covering || trayOnRight) renderPage(graphics, font, spread.left(), page, ax, ay, sketches, partialTick);
        if (!covering || !trayOnRight) {
            renderPage(graphics, font, spread.right(), page + 1, ax, ay, sketches, partialTick);
        }
        if (tray.holding()) tip.clear();
        if (covering) tray.render(graphics, font, trayPage(spread), ax, ay, tip);
        layout.end(graphics);
        for (BestiaryPage.Sketch sketch : sketches) sketch.draw(graphics, portraits, layout.toScreen(sketch.area()));
        layout.begin(graphics);
        tray.renderHeld(graphics, ax, ay);
        peel.renderLifted(graphics);
        layout.end(graphics);
        tip.render(graphics, font, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || query == null) return false;
        JournalLayout layout = JournalGui.layout();
        double ax = layout.artX(mouseX);
        double ay = layout.artY(mouseY);
        Spread spread = spread();
        if (tray.isOpen()) return tray.mouseClicked(trayPage(spread), ax, ay);
        if (query.focused()) return query.mouseClicked(ax, ay, button);
        if (shownPage < contentPages()) return false;
        return pressPhoto(spread.left(), shownPage, ax, ay) || pressPhoto(spread.right(), shownPage + 1, ax, ay);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        JournalLayout layout = JournalGui.layout();
        double ax = layout.artX(mouseX);
        double ay = layout.artY(mouseY);
        return tray.isOpen() ? tray.mouseDragged(ax, ay) : peel.drag(ax, ay);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        JournalLayout layout = JournalGui.layout();
        return tray.isOpen() ? tray.mouseReleased(layout.artX(mouseX), layout.artY(mouseY)) : peel.release(this::detach);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        JournalLayout layout = JournalGui.layout();
        return tray.isOpen() && tray.mouseScrolled(trayPage(spread()), layout.artX(mouseX), layout.artY(mouseY), scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (tray.isOpen()) return tray.keyPressed(keyCode);
        return query != null && query.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return query != null && query.charTyped(codePoint, modifiers);
    }

    final void renderFrame(GuiGraphics graphics, Area frame, E entry, int ax, int ay, List<BestiaryPage.Sketch> sketches) {
        boolean onRight = frame.x() < spread().right().x();
        BestiaryPage.renderFrame(graphics, frame, photo(entry), key(entry), sketch(entry, BestiaryPage.mounted(frame), true), ax, ay, tip, peel, sketches, tray.dropsOn(frame),
                () -> openTray(photosOf(entry), frame, onRight));
    }

    final int note(GuiGraphics graphics, Font font, Area page, Component text, @Nullable Component help, int y, int maxLines, int ax, int ay) {
        BestiaryArt.Lines lines = BestiaryArt.lines(font, text, page.width(), maxLines);
        BestiaryArt.draw(graphics, font, lines, page.x(), y, JournalPalette.INK);
        int height = lines.lines().size() * font.lineHeight;
        if (new Area(page.x(), y, page.width(), height).contains(ax, ay)) {
            if (help != null) tip.show(help);
            else if (lines.clipped()) tip.show(text);
        }
        return y + height;
    }

    private void renderPage(GuiGraphics graphics, Font font, Area page, int index, int ax, int ay, List<BestiaryPage.Sketch> sketches, float partialTick) {
        if (index == SUMMARY_PAGE) {
            renderSummary(graphics, font, page, ax, ay);
        } else if (index < contentPages()) {
            renderContents(graphics, font, page, sheet(index), ax, ay, sketches, partialTick);
        } else {
            Album<E> shown = album();
            int position = index - contentPages();
            if (position >= shown.known()) return;
            renderEntry(graphics, font, page, shown.entries().get(position), ax, ay, sketches);
        }
        JournalGui.layout().drawPageNumber(graphics, font, index + 1, page.x() + page.width() / 2, JournalPalette.INK_FADED);
    }

    private void renderContents(GuiGraphics graphics, Font font, Area page, Sheet sheet, int ax, int ay, List<BestiaryPage.Sketch> sketches, float partialTick) {
        Album<E> shown = album();
        List<E> list = shown.entries();
        if (sheet.header()) renderHeader(graphics, font, page, ax, ay, partialTick);
        if (list.isEmpty()) {
            Component note = text(found().isEmpty() ? "empty" : "no_match");
            BestiaryArt.draw(graphics, font, BestiaryArt.lines(font, note, page.width(), 6), page.x(), listTop(page, true) + 2, JournalPalette.INK_FADED);
            return;
        }
        for (int i = 0; i < sheet.cells() && sheet.first() + i < list.size(); i++) {
            Area cell = cellArea(page, sheet.header(), i);
            int index = sheet.first() + i;
            E entry = list.get(index);
            boolean known = index < shown.known();
            JournalControls controls = JournalGui.controls();
            boolean hovered = known ? controls.button(graphics, cell, () -> openEntry(index)) : controls.region(graphics, cell);
            if (hovered) {
                if (known) ButtonStyle.HOVER_FRAME.draw(graphics, cell);
                tip.show(known ? name(entry) : text("unknown"));
            }
            Area avatar = new Area(cell.x() + AVATAR_INSET, cell.y() + AVATAR_INSET, cell.width() - 2 * AVATAR_INSET, cell.height() - 2 * AVATAR_INSET);
            sketch(entry, avatar, known).ifPresent(sketches::add);
        }
    }

    private void renderHeader(GuiGraphics graphics, Font font, Area page, int ax, int ay, float partialTick) {
        graphics.drawString(font, chapterName().orElseGet(this::title), page.x(), page.y() + 2, JournalPalette.INK, false);
        if (query.render(graphics, searchArea(page), ax, ay, partialTick) && !query.focused()) {
            tip.showLines(searchHelp);
        }
        renderOptions(graphics, font, page);
    }

    private void renderSummary(GuiGraphics graphics, Font font, Area page, int ax, int ay) {
        if (ClientPhotos.available()) {
            Area frame = BestiaryPage.frame(page);
            boolean hovered = JournalGui.controls().button(graphics, frame, () -> openTray(revealing(anyPhotos()), frame, true));
            BestiaryArt.attachSlot(graphics, font, frame, hovered || tray.dropsOn(frame));
            if (hovered) tip.show(BestiaryPage.ATTACH_TIP);
            note(graphics, font, page, text("attach_hint"), text("attach_help"), frame.bottom() + NOTE_GAP, HINT_LINES, ax, ay);
        } else {
            graphics.drawString(font, text("progress_title"), page.x(), page.y() + 2, JournalPalette.INK, false);
            MarkerArt.underline(graphics, page.x(), page.y() + font.lineHeight + 3, page.width(), true);
            if (found().isEmpty()) {
                note(graphics, font, page, text("unlock"), null, page.y() + TITLE_HEIGHT + 4, HINT_LINES, ax, ay);
            }
        }
        graphics.drawString(font, text("progress_total", found().size(), found().size() + missing().size()), page.x(), progressTop(font, page), JournalPalette.INK_SOFT, false);
        List<ChapterRow<C>> rows = chapters();
        renderChapters(graphics, font, page, rows);
    }

    private void renderChapters(GuiGraphics graphics, Font font, Area page, List<ChapterRow<C>> rows) {
        int top = chapterTop(font, page);
        int count = rows.size();
        ChapterRow<C> caption = null;
        for (int i = 0; i < count; i++) {
            ChapterRow<C> row = rows.get(i);
            int left = page.x() + (page.width() + SEGMENT_GAP) * i / count;
            int right = page.x() + (page.width() + SEGMENT_GAP) * (i + 1) / count - SEGMENT_GAP;
            Area segment = new Area(left, top, Math.max(1, right - left), ClientSettings.CHAPTER_BAR_HEIGHT.value());
            boolean selected = row.key().equals(chapter);
            boolean hovered = JournalGui.controls().button(graphics, segment, () -> pickChapter(row.key()));
            renderSegment(graphics, segment, i, row, selected || hovered);
            if (hovered || selected && caption == null) caption = row;
        }
        if (caption == null) return;
        String numbers = " " + caption.found() + "/" + caption.total();
        int numbersWidth = font.width(numbers);
        int captionY = top + ClientSettings.CHAPTER_BAR_HEIGHT.value() + SEGMENT_GAP * 2;
        BestiaryArt.draw(graphics, font, BestiaryArt.lines(font, caption.name(), page.width() - numbersWidth, 1), page.x(), captionY, JournalPalette.INK);
        graphics.drawString(font, numbers, page.x() + page.width() - numbersWidth, captionY, JournalPalette.INK_SOFT, false);
    }

    private void renderSegment(GuiGraphics graphics, Area segment, int index, ChapterRow<C> row, boolean marked) {
        int edge = marked ? JournalPalette.INK : JournalPalette.INK_FADED;
        graphics.fill(segment.x(), segment.y(), segment.right(), segment.y() + 1, edge);
        graphics.fill(segment.x(), segment.bottom() - 1, segment.right(), segment.bottom(), edge);
        graphics.fill(segment.x(), segment.y(), segment.x() + 1, segment.bottom(), edge);
        graphics.fill(segment.right() - 1, segment.y(), segment.right(), segment.bottom(), edge);
        ChapterBar.fill(graphics, segment.x() + 1, segment.y() + 1, segment.width() - 2, segment.height() - 2, row.found(), row.total(), index, hatchChapter(row.key()), hatchDimension(row.key()));
    }

    private void renderOptions(GuiGraphics graphics, Font font, Area page) {
        JournalControls controls = JournalGui.controls();
        Area sort = sortArea(page);
        int textY = sort.y() + (sort.height() - font.lineHeight) / 2 + 1;
        if (controls.button(graphics, sort, () -> changeOption(sort()::cycle))) {
            ButtonStyle.HOVER_FRAME.draw(graphics, new Area(sort.x() - CHAPTER_PAD, sort.y(), sort.width() + 2 * CHAPTER_PAD, sort.height()));
        }
        graphics.drawString(font, text("sort", WanderersJournal.text(sort().get().key())), sort.x(), textY, JournalPalette.INK, false);
        Area hide = hideArea(page);
        MarkerArt.checkbox(graphics, controls.artButton(graphics, hide,
                () -> changeOption(() -> hideUnknown().set(!hideUnknown().on()))), hideUnknown().on());
        graphics.drawString(font, text("hide_unknown"), hide.x() + MarkerArt.CHECKBOX + LABEL_GAP, hide.y() + (hide.height() - font.lineHeight) / 2 + 1, JournalPalette.INK, false);
    }

    private static void changeOption(Runnable change) {
        change.run();
        ClientSettings.FILE.save();
        JournalSounds.click();
    }

    private void pickChapter(C picked) {
        chapter = picked.equals(chapter) ? null : picked;
        JournalSounds.click();
        JournalScreen.showSpread(0);
    }

    private void openEntry(int position) {
        JournalSounds.page();
        JournalScreen.showSpread((contentPages() + position) / 2);
    }

    private void openTray(PhotoTray.Target target, Area frame, boolean onRight) {
        JournalSounds.click();
        trayOnRight = onRight;
        tray.open(target, shownPage, frame);
    }

    private PhotoTray.Target revealing(PhotoTray.Target target) {
        return new PhotoTray.Target(target.title(), target.none(), photo -> target.choices().apply(photo).stream().map(this::revealing).toList(), target.filled());
    }

    private PhotoTray.Choice revealing(PhotoTray.Choice choice) {
        return new PhotoTray.Choice(choice.key(), choice.name(), () -> attachAndReveal(choice));
    }

    private void attachAndReveal(PhotoTray.Choice choice) {
        choice.attach().run();
        toReveal = choice.key();
    }

    private void revealAttached() {
        List<E> entries = album().entries();
        for (int position = 0; position < entries.size(); position++) {
            if (!key(entries.get(position)).equals(toReveal)) continue;
            JournalScreen.showSpread((contentPages() + position) / 2);
            toReveal = null;
            return;
        }
    }

    private boolean pressPhoto(Area page, int index, double ax, double ay) {
        Album<E> shown = album();
        int position = index - contentPages();
        if (position < 0 || position >= shown.known()) return false;
        E entry = shown.entries().get(position);
        return !photo(entry).isEmpty() && peel.press(BestiaryPage.frame(page), key(entry), photo(entry), ax, ay);
    }

    private Optional<Component> chapterName() {
        return chapters().stream().filter(row -> row.key().equals(chapter)).findFirst().map(ChapterRow::name);
    }

    private Album<E> album() {
        AlbumKey<C> key = new AlbumKey<>(revision(), query == null ? "" : query.value(), chapter, sort().get().key(), hideUnknown().on());
        if (key.equals(albumKey)) return album;
        CatalogQuery<E> search = CatalogQuery.parse(key.query(), facets());
        List<E> found = new ArrayList<>();
        for (E entry : found()) if (shows(entry, search)) found.add(entry);
        List<E> entries = sort().get().order(found);
        int known = entries.size();
        if (!key.hideUnknown() && !search.revealing()) {
            for (E entry : missing()) if (shows(entry, search)) entries.add(entry);
        }
        albumKey = key;
        album = new Album<>(List.copyOf(entries), known);
        return album;
    }

    private boolean shows(E entry, CatalogQuery<E> search) {
        return (chapter == null || inChapter(entry, chapter)) && search.test(entry);
    }

    private int progressTop(Font font, Area page) {
        if (ClientPhotos.available()) {
            return BestiaryPage.frame(page).bottom() + NOTE_GAP + hintLines(font, page, "attach_hint") * font.lineHeight + NOTE_GAP;
        }
        int top = page.y() + TITLE_HEIGHT + 4;
        return found().isEmpty() ? top + hintLines(font, page, "unlock") * font.lineHeight + NOTE_GAP : top;
    }

    private int hintLines(Font font, Area page, String key) {
        return BestiaryArt.lines(font, text(key), page.width(), HINT_LINES).lines().size();
    }

    private int chapterTop(Font font, Area page) {
        return progressTop(font, page) + font.lineHeight + NOTE_GAP;
    }

    private int contentPages() {
        Area page = spread().left();
        int full = cellsPerPage(page, false);
        int pages = 2 + Mth.positiveCeilDiv(Math.max(0, album().entries().size() - cellsPerPage(page, true)), full);
        return pages + pages % 2;
    }

    private Area trayPage(Spread spread) {
        return trayOnRight ? spread.right() : spread.left();
    }

    private static Sheet sheet(int index) {
        Area page = spread().left();
        int head = cellsPerPage(page, true);
        if (index == HEADER_PAGE) return new Sheet(0, head, true);
        int full = cellsPerPage(page, false);
        return new Sheet(head + (index - 2) * full, full, false);
    }

    private static int optionsTop(Area page) {
        return searchArea(page).bottom() + OPTION_ROW - MarkerArt.CHECKBOX;
    }

    private static Area sortArea(Area page) {
        return new Area(page.x(), optionsTop(page), page.width(), MarkerArt.CHECKBOX);
    }

    private static Area hideArea(Area page) {
        return new Area(page.x(), optionsTop(page) + OPTION_ROW, page.width(), MarkerArt.CHECKBOX);
    }

    static Spread spread() {
        Area content = JournalGui.layout().contentArt(SectionLayout.SPREAD);
        return Spread.of(new Area(content.x(), content.y(), content.width(), JournalGui.layout().pageNumberY() - PAGE_NUMBER_GAP - content.y()));
    }

    private static Area searchArea(Area page) {
        return new Area(page.x(), page.y() + TITLE_HEIGHT, page.width(), CONTROL_HEIGHT);
    }

    private static int listTop(Area page, boolean header) {
        return header ? optionsTop(page) + OPTION_ROW + MarkerArt.CHECKBOX + LIST_GAP : page.y();
    }

    private static int columns(Area page) {
        return Math.max(1, (page.width() + CELL_PITCH - CELL) / CELL_PITCH);
    }

    private static int cellsPerPage(Area page, boolean header) {
        return columns(page) * Math.max(1, (page.bottom() - listTop(page, header) + CELL_PITCH - CELL) / CELL_PITCH);
    }

    private static Area cellArea(Area page, boolean header, int index) {
        int columns = columns(page);
        int left = page.x() + (page.width() - (columns * CELL_PITCH - (CELL_PITCH - CELL))) / 2;
        return new Area(left + index % columns * CELL_PITCH, listTop(page, header) + index / columns * CELL_PITCH, CELL, CELL);
    }

    private record Album<E>(List<E> entries, int known) {
    }

    private record AlbumKey<C>(int revision, String query, @Nullable C chapter, String sort, boolean hideUnknown) {
    }

    private record Sheet(int first, int cells, boolean header) {
    }
}
