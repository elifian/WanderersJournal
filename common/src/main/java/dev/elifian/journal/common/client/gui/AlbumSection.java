package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.album.AlbumEntry;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.api.JournalSection;
import dev.elifian.journal.common.api.SectionLayout;
import dev.elifian.journal.common.api.TabShape;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.album.ClientAlbum;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryArt;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryPage;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryTip;
import dev.elifian.journal.common.client.gui.photo.PhotoArt;
import dev.elifian.journal.common.client.gui.photo.PhotoPeel;
import dev.elifian.journal.common.client.gui.photo.PhotoTray;
import dev.elifian.journal.common.client.marker.MarkerArt;
import dev.elifian.journal.common.client.photo.ClientPhotos;
import dev.elifian.journal.common.module.JournalModule;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class AlbumSection implements JournalSection {

    public static final ResourceLocation ID = WanderersJournal.id("album");

    private static final String PHOTO_KEY = "album/";
    private static final ResourceLocation NEW_PAGE = WanderersJournal.id("album/new");
    private static final int TITLE_HEIGHT = 14;
    private static final int CONTROL_HEIGHT = 14;
    private static final int HINT_LINES = 6;
    private static final int THUMB = 16;
    private static final int ROW = THUMB + 2;
    private static final int ROW_PITCH = ROW + 2;
    private static final int SUMMARY_PAGE = 0;

    private final BestiaryTip tip = new BestiaryTip();
    private final PhotoPeel peel = new PhotoPeel();
    private final PhotoTray tray = new PhotoTray(peel);
    private final Note[] notes = {new Note(), new Note()};
    private boolean trayOnRight;
    private int shownPage;
    private @Nullable UUID toReveal;
    private @Nullable UUID toFocus;

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component title() {
        return WanderersJournal.text("section.album");
    }

    @Override
    public boolean shown() {
        return ClientModules.enabled(JournalModule.ALBUM);
    }

    @Override
    public TabShape tab() {
        return TabShape.STRAIGHT;
    }

    @Override
    public ResourceLocation icon() {
        return JournalSprites.tabIcon("album");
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
        return contentPages() + ClientAlbum.album().entries().size();
    }

    @Override
    public void open(int left, int top, int width, int height) {
        tray.close();
        commitAll();
        for (Note note : notes) note.reset();
    }

    @Override
    public void close() {
        tray.close();
        commitAll();
        toReveal = null;
        toFocus = null;
    }

    @Override
    public void render(GuiGraphics graphics, int page, int mouseX, int mouseY, float partialTick) {
        JournalLayout layout = JournalGui.layout();
        Font font = JournalFonts.font();
        Spread spread = CatalogSection.spread();
        int ax = Mth.floor(layout.artX(mouseX));
        int ay = Mth.floor(layout.artY(mouseY));
        shownPage = page;
        if (toReveal != null) reveal();
        for (int side = 0; side < notes.length; side++) follow(notes[side], entryAt(page + side));
        if (tray.isOpen() && tray.anchor() != page) tray.close();
        tip.clear();
        layout.begin(graphics);
        boolean covering = tray.isOpen();
        if (!covering || trayOnRight) renderPage(graphics, font, spread.left(), page, notes[0], ax, ay);
        if (!covering || !trayOnRight) renderPage(graphics, font, spread.right(), page + 1, notes[1], ax, ay);
        if (tray.holding()) tip.clear();
        if (covering) tray.render(graphics, font, trayPage(spread), ax, ay, tip);
        layout.end(graphics);
        layout.begin(graphics);
        tray.renderHeld(graphics, ax, ay);
        peel.renderLifted(graphics);
        layout.end(graphics);
        tip.render(graphics, font, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        JournalLayout layout = JournalGui.layout();
        double ax = layout.artX(mouseX);
        double ay = layout.artY(mouseY);
        Spread spread = CatalogSection.spread();
        if (tray.isOpen()) return tray.mouseClicked(trayPage(spread), ax, ay);
        for (Note note : notes) {
            if (note.area == null || note.entry == null || !note.box.contains(ax, ay)) continue;
            focus(note);
            note.area.mouseClicked(ax, ay);
            return true;
        }
        commitAll();
        return pressPhoto(spread.left(), shownPage, ax, ay) || pressPhoto(spread.right(), shownPage + 1, ax, ay);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        JournalLayout layout = JournalGui.layout();
        double ax = layout.artX(mouseX);
        double ay = layout.artY(mouseY);
        if (tray.isOpen()) return tray.mouseDragged(ax, ay);
        Note editing = editing();
        if (editing != null && editing.area.mouseDragged(ax, ay)) return true;
        return peel.drag(ax, ay);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        JournalLayout layout = JournalGui.layout();
        if (tray.isOpen()) return tray.mouseReleased(layout.artX(mouseX), layout.artY(mouseY));
        for (Note note : notes) {
            if (note.area != null) note.area.mouseReleased();
        }
        return peel.release(this::detach);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        JournalLayout layout = JournalGui.layout();
        double ax = layout.artX(mouseX);
        double ay = layout.artY(mouseY);
        if (tray.isOpen()) return tray.mouseScrolled(trayPage(CatalogSection.spread()), ax, ay, scrollY);
        Note editing = editing();
        if (editing == null || !editing.box.contains(ax, ay)) return false;
        editing.area.scroll(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (tray.isOpen()) return tray.keyPressed(keyCode);
        Note editing = editing();
        if (editing == null) return false;
        if (keyCode == InputConstants.KEY_ESCAPE) commit(editing);
        else editing.area.keyPressed(keyCode, scanCode, modifiers);
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        Note editing = editing();
        if (editing == null) return false;
        editing.area.charTyped(codePoint);
        return true;
    }

    private void renderPage(GuiGraphics graphics, Font font, Area page, int index, Note note, int ax, int ay) {
        if (index == SUMMARY_PAGE) {
            renderSummary(graphics, font, page, ax, ay);
        } else if (index < contentPages()) {
            renderContents(graphics, font, page, index, ax, ay);
        } else {
            Optional<AlbumEntry> entry = entryAt(index);
            if (entry.isEmpty()) return;
            renderEntry(graphics, font, page, entry.get(), note, ax, ay);
        }
        JournalGui.layout().drawPageNumber(graphics, font, index + 1, page.x() + page.width() / 2, JournalPalette.INK_FADED);
    }

    private void renderSummary(GuiGraphics graphics, Font font, Area page, int ax, int ay) {
        boolean owned = ClientAlbum.owned();
        int size = ClientAlbum.album().entries().size();
        boolean room = owned && size < ClientAlbum.maxEntries();
        int y;
        if (ClientPhotos.available() && room) {
            Area frame = BestiaryPage.frame(page);
            boolean hovered = JournalGui.controls().button(graphics, frame, () -> openTray(newPhotoPage(), frame, true));
            BestiaryArt.attachSlot(graphics, font, frame, hovered || tray.dropsOn(frame));
            if (hovered) tip.show(text("attach_tip"));
            y = frame.bottom() + CatalogSection.NOTE_GAP;
        } else {
            graphics.drawString(font, title(), page.x(), page.y() + 2, JournalPalette.INK, false);
            MarkerArt.underline(graphics, page.x(), page.y() + font.lineHeight + 3, page.width(), true);
            y = page.y() + TITLE_HEIGHT + 4;
        }
        y = note(graphics, font, page, text(owned ? "hint" : "no_owner"), y, JournalPalette.INK) + CatalogSection.NOTE_GAP;
        if (!owned) return;
        y = note(graphics, font, page, text("count", size, ClientAlbum.maxEntries()), y, JournalPalette.INK_FADED) + CatalogSection.NOTE_GAP;
        Area add = new Area(page.x(), y, page.width(), CONTROL_HEIGHT);
        boolean hovered = JournalGui.controls().button(graphics, add, room, this::addPage);
        if (hovered) ButtonStyle.HOVER_FRAME.draw(graphics, add);
        Component label = text("add");
        graphics.drawString(font, label, add.x() + (add.width() - font.width(label)) / 2, add.y() + (add.height() - font.lineHeight) / 2 + 1, room ? JournalPalette.INK : JournalPalette.INK_FADED, false);
        if (!room && add.contains(ax, ay)) tip.show(text("full", ClientAlbum.maxEntries()));
    }

    private void renderContents(GuiGraphics graphics, Font font, Area page, int index, int ax, int ay) {
        List<AlbumEntry> entries = ClientAlbum.album().entries();
        if (entries.isEmpty()) {
            note(graphics, font, page, text("empty"), page.y() + 2, JournalPalette.INK_FADED);
            return;
        }
        int rows = rowsPerPage(page);
        int first = (index - 1) * rows;
        JournalControls controls = JournalGui.controls();
        for (int i = 0; i < rows && first + i < entries.size(); i++) {
            int position = first + i;
            AlbumEntry entry = entries.get(position);
            Area row = new Area(page.x(), page.y() + i * ROW_PITCH, page.width(), ROW);
            if (controls.button(graphics, row, () -> openEntry(position))) ButtonStyle.HOVER_FRAME.draw(graphics, row);
            if (!entry.photo().isEmpty()) PhotoArt.photo(graphics, entry.photo(), row.x() + 1, row.y() + 1, THUMB);
            int textX = row.x() + THUMB + 5;
            String heading = font.plainSubstrByWidth(heading(entry).getString(), row.right() - textX - 2);
            graphics.drawString(font, heading, textX, row.y() + (ROW - font.lineHeight) / 2 + 1, entry.text().isBlank() ? JournalPalette.INK_FADED : JournalPalette.INK, false);
        }
    }

    private void renderEntry(GuiGraphics graphics, Font font, Area page, AlbumEntry entry, Note note, int ax, int ay) {
        int top = page.y();
        if (!entry.photo().isEmpty() || ClientPhotos.available()) {
            Area frame = BestiaryPage.frame(page);
            boolean onRight = frame.x() < CatalogSection.spread().right().x();
            BestiaryPage.renderFrame(graphics, frame, entry.photo(), key(entry.id()), Optional.empty(), ax, ay, tip, peel, List.of(), tray.dropsOn(frame), () -> openTray(photosFor(entry), frame, onRight));
            top = frame.bottom() + CatalogSection.NOTE_GAP;
        }
        Area delete = new Area(page.right() - JournalIcon.SIZE, page.bottom() - JournalIcon.SIZE, JournalIcon.SIZE, JournalIcon.SIZE);
        renderNote(graphics, note, entry, new Area(page.x(), top, page.width(), delete.y() - top));
        JournalButton button = JournalGui.controls().artButton(graphics, delete, () -> tearOut(entry));
        button.draw(graphics, JournalIcon.DELETE.framed());
        if (button.hovered()) tip.show(text(entry.photo().isEmpty() ? "delete" : "delete_photo"));
    }

    private void renderNote(GuiGraphics graphics, Note note, AlbumEntry entry, Area box) {
        int lines = Math.max(1, box.height() / TextArea.LINE_PITCH);
        int limit = ClientAlbum.maxText();
        if (note.area == null || note.lines != lines || note.limit != limit) {
            commit(note);
            note.area = new TextArea(box.width(), lines, limit, text("write_hint"));
            note.lines = lines;
            note.limit = limit;
            note.revision = -1;
        }
        if (!note.area.focused() && note.revision != ClientAlbum.revision()) {
            note.area.setValue(entry.text());
            note.revision = ClientAlbum.revision();
        }
        if (entry.id().equals(toFocus)) {
            focus(note);
            toFocus = null;
        }
        note.box = box;
        note.area.render(graphics, box.x(), box.y());
    }

    private int note(GuiGraphics graphics, Font font, Area page, Component text, int y, int colour) {
        BestiaryArt.Lines lines = BestiaryArt.lines(font, text, page.width(), HINT_LINES);
        BestiaryArt.draw(graphics, font, lines, page.x(), y, colour);
        return y + lines.lines().size() * font.lineHeight;
    }

    private void follow(Note note, Optional<AlbumEntry> entry) {
        UUID id = entry.map(AlbumEntry::id).orElse(null);
        if (Objects.equals(id, note.entry)) return;
        commit(note);
        note.entry = id;
        note.box = Area.EMPTY;
        note.revision = -1;
    }

    private void focus(Note note) {
        for (Note other : notes) {
            if (other != note) commit(other);
        }
        if (note.area != null) note.area.setFocused(true);
    }

    private void commitAll() {
        for (Note note : notes) commit(note);
    }

    private void commit(Note note) {
        if (note.area == null || !note.area.focused()) return;
        note.area.setFocused(false);
        note.revision = ClientAlbum.revision();
        if (note.entry == null) return;
        String value = note.area.value();
        ClientAlbum.album().entry(note.entry).filter(entry -> !entry.text().equals(value)).ifPresent(entry -> ClientAlbum.write(entry.id(), value));
    }

    private @Nullable Note editing() {
        for (Note note : notes) {
            if (note.area != null && note.area.focused()) return note;
        }
        return null;
    }

    private void addPage() {
        JournalSounds.click();
        commitAll();
        UUID id = UUID.randomUUID();
        ClientAlbum.write(id, "");
        toReveal = id;
    }

    private void addPhotoPage(ClientPhotos.InventoryPhoto photo) {
        UUID id = UUID.randomUUID();
        ClientAlbum.write(id, "");
        ClientAlbum.attach(photo.slot(), photo.index(), id);
        toReveal = id;
    }

    private void tearOut(AlbumEntry entry) {
        JournalSounds.delete();
        for (Note note : notes) {
            if (entry.id().equals(note.entry) && note.area != null) note.area.setFocused(false);
        }
        ClientAlbum.delete(entry.id());
    }

    private void detach(ResourceLocation key) {
        ClientAlbum.detach(UUID.fromString(key.getPath().substring(PHOTO_KEY.length())));
    }

    private void reveal() {
        List<AlbumEntry> entries = ClientAlbum.album().entries();
        for (int position = 0; position < entries.size(); position++) {
            if (!entries.get(position).id().equals(toReveal)) continue;
            JournalScreen.showSpread((contentPages() + position) / 2);
            toFocus = toReveal;
            toReveal = null;
            return;
        }
    }

    private void openEntry(int position) {
        JournalSounds.page();
        commitAll();
        JournalScreen.showSpread((contentPages() + position) / 2);
    }

    private void openTray(PhotoTray.Target target, Area frame, boolean onRight) {
        JournalSounds.click();
        commitAll();
        trayOnRight = onRight;
        tray.open(target, shownPage, frame);
    }

    private PhotoTray.Target photosFor(AlbumEntry entry) {
        return PhotoTray.Target.single(WanderersJournal.text("photos.title"), text("picker_none"), photo -> List.of(new PhotoTray.Choice(key(entry.id()), heading(entry), () -> ClientAlbum.attach(photo.slot(), photo.index(), entry.id()))));
    }

    private PhotoTray.Target newPhotoPage() {
        return PhotoTray.Target.single(WanderersJournal.text("photos.title"), text("picker_none"), photo -> List.of(new PhotoTray.Choice(NEW_PAGE, text("add"), () -> addPhotoPage(photo))));
    }

    private boolean pressPhoto(Area page, int index, double ax, double ay) {
        Optional<AlbumEntry> entry = entryAt(index);
        return entry.isPresent() && !entry.get().photo().isEmpty() && peel.press(BestiaryPage.frame(page), key(entry.get().id()), entry.get().photo(), ax, ay);
    }

    private Optional<AlbumEntry> entryAt(int index) {
        List<AlbumEntry> entries = ClientAlbum.album().entries();
        int position = index - contentPages();
        return position >= 0 && position < entries.size() ? Optional.of(entries.get(position)) : Optional.empty();
    }

    private int contentPages() {
        int rows = rowsPerPage(CatalogSection.spread().left());
        int pages = 1 + Math.max(1, Mth.positiveCeilDiv(ClientAlbum.album().entries().size(), rows));
        return pages + pages % 2;
    }

    private Area trayPage(Spread spread) {
        return trayOnRight ? spread.right() : spread.left();
    }

    private Component heading(AlbumEntry entry) {
        Optional<String> line = entry.text().lines().map(String::strip).filter(text -> !text.isEmpty()).findFirst();
        if (line.isPresent()) return Component.literal(line.get());
        return text(entry.photo().isEmpty() ? "blank" : "photo");
    }

    private static int rowsPerPage(Area page) {
        return Math.max(1, (page.height() + ROW_PITCH - ROW) / ROW_PITCH);
    }

    private static ResourceLocation key(UUID entry) {
        return WanderersJournal.id(PHOTO_KEY + entry);
    }

    private static MutableComponent text(String key, Object... args) {
        return WanderersJournal.text("album." + key, args);
    }

    private static final class Note {

        private @Nullable UUID entry;
        private @Nullable TextArea area;
        private Area box = Area.EMPTY;
        private int lines;
        private int limit;
        private int revision = -1;

        private void reset() {
            entry = null;
            area = null;
            box = Area.EMPTY;
            revision = -1;
        }
    }
}
