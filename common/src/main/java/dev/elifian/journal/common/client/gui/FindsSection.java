package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.api.PhotoView;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.catalog.CatalogQuery;
import dev.elifian.journal.common.client.find.ClientFinds;
import dev.elifian.journal.common.client.find.FindSort;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryPage;
import dev.elifian.journal.common.client.gui.photo.PhotoTray;
import dev.elifian.journal.common.client.photo.ClientPhotos.InventoryPhoto;
import dev.elifian.journal.common.config.ChoiceSetting;
import dev.elifian.journal.common.config.Toggle;
import dev.elifian.journal.common.find.FindEntry;
import dev.elifian.journal.common.find.FindPhotos;
import dev.elifian.journal.common.find.FindService;
import dev.elifian.journal.common.module.JournalModule;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

public final class FindsSection extends CatalogSection<FindEntry, ResourceLocation> {

    public static final ResourceLocation ID = WanderersJournal.id("finds");

    private static final int DESCRIPTION_LINES = 12;
    private static final CatalogQuery.Facets<FindEntry> FACETS = new CatalogQuery.Facets<>() {

        @Override
        public boolean named(FindEntry entry, String text) {
            return CatalogQuery.mentions(FindService.name(entry).getString(), text) || CatalogQuery.mentions(kind(entry.kind()).getString(), text);
        }

        @Override
        public ResourceLocation id(FindEntry entry) {
            return entry.id();
        }

        @Override
        public boolean tagged(FindEntry entry, String text) {
            return entry.blocks().stream().anyMatch(block -> tagged(block, text));
        }

        @Override
        public String description(FindEntry entry) {
            return entry.description().map(I18n::get).orElse("");
        }

        private static boolean tagged(ExtraCodecs.TagOrElementLocation block, String text) {
            if (block.tag()) return block.id().toString().contains(text);
            return BuiltInRegistries.BLOCK.getHolder(block.id()).filter(holder -> CatalogQuery.tagged(holder, text)).isPresent();
        }
    };

    public FindsSection() {
        super("finds");
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component title() {
        return WanderersJournal.text("section.finds");
    }

    @Override
    public boolean shown() {
        return ClientModules.enabled(JournalModule.FINDS) && ClientFinds.CATALOG.available();
    }

    @Override
    int revision() {
        return ClientFinds.CATALOG.revision();
    }

    @Override
    List<FindEntry> found() {
        return ClientFinds.CATALOG.found();
    }

    @Override
    List<FindEntry> missing() {
        return ClientFinds.CATALOG.missing();
    }

    @Override
    List<ChapterRow<ResourceLocation>> chapters() {
        return ClientFinds.CATALOG.progress().stream().map(row -> new ChapterRow<>(row.chapter(), kind(row.chapter()), row.found(), row.total())).toList();
    }

    @Override
    ResourceLocation hatchChapter(ResourceLocation kind) {
        return kind;
    }

    @Override
    boolean inChapter(FindEntry entry, ResourceLocation kind) {
        return entry.kind().equals(kind);
    }

    @Override
    ChoiceSetting<FindSort> sort() {
        return ClientSettings.FINDS_SORT;
    }

    @Override
    Toggle hideUnknown() {
        return ClientSettings.FINDS_HIDE_UNKNOWN;
    }

    @Override
    CatalogQuery.Facets<FindEntry> facets() {
        return FACETS;
    }

    @Override
    ResourceLocation key(FindEntry entry) {
        return entry.id();
    }

    @Override
    Component name(FindEntry entry) {
        return FindService.name(entry);
    }

    @Override
    Optional<BestiaryPage.Sketch> sketch(FindEntry entry, Area area, boolean known) {
        return Optional.of(new BestiaryPage.Scene(area, ClientFinds.picture(entry), known));
    }

    @Override
    void renderEntry(GuiGraphics graphics, Font font, Area page, FindEntry entry, int ax, int ay, List<BestiaryPage.Sketch> sketches) {
        Area frame = BestiaryPage.frame(page);
        renderFrame(graphics, frame, entry, ax, ay, sketches);
        int y = BestiaryPage.renderName(graphics, font, page, name(entry), frame.bottom() + 4, ax, ay, tip);
        Component kind = kind(entry.kind());
        graphics.drawString(font, kind, page.x() + (page.width() - font.width(kind)) / 2, y, JournalPalette.INK_SOFT, false);
        y += font.lineHeight + NOTE_GAP;
        Component description = entry.description().<Component>map(Component::translatable).orElseGet(() -> text("no_notes"));
        note(graphics, font, page, description, null, y, Math.min(DESCRIPTION_LINES, (page.bottom() - y) / font.lineHeight), ax, ay);
    }

    @Override
    ItemStack photo(FindEntry entry) {
        return ClientFinds.CATALOG.photo(entry.id());
    }

    @Override
    void detach(ResourceLocation find) {
        ClientFinds.detach(find);
    }

    @Override
    PhotoTray.Target photosOf(FindEntry entry) {
        Component title = WanderersJournal.text("photos.title_for", name(entry));
        return PhotoTray.Target.single(title, text("picker.none_for"),
                photo -> depicts(entry, photo) ? List.of(choice(photo, entry)) : List.of());
    }

    @Override
    PhotoTray.Target anyPhotos() {
        return PhotoTray.Target.batch(WanderersJournal.text("photos.title"), text("picker.none"), FindsSection::choices,
                find -> !ClientFinds.CATALOG.photo(find).isEmpty());
    }

    private static List<PhotoTray.Choice> choices(InventoryPhoto photo) {
        List<FindEntry> depicted = photo.view().map(view -> depicted(ClientFinds.CATALOG.entries(), view)).orElse(List.of());
        return depicted.stream().map(entry -> choice(photo, entry)).toList();
    }

    private static PhotoTray.Choice choice(InventoryPhoto photo, FindEntry entry) {
        return new PhotoTray.Choice(entry.id(), FindService.name(entry), () -> ClientFinds.attach(photo.slot(), photo.index(), entry.id()));
    }

    private static boolean depicts(FindEntry entry, InventoryPhoto photo) {
        return photo.view().filter(view -> !depicted(List.of(entry), view).isEmpty()).isPresent();
    }

    private static List<FindEntry> depicted(List<FindEntry> entries, PhotoView view) {
        ClientLevel level = Minecraft.getInstance().level;
        return FindPhotos.depicted(entries, view, level, level.registryAccess());
    }

    private static Component kind(ResourceLocation kind) {
        return WanderersJournal.text("finds.kind." + kind.getNamespace() + "." + kind.getPath());
    }
}
