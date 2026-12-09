package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.BestiaryEntry;
import dev.elifian.journal.common.bestiary.BestiaryCatalog;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.bestiary.BestiarySort;
import dev.elifian.journal.common.client.bestiary.ClientBestiary;
import dev.elifian.journal.common.client.catalog.CatalogQuery;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryArt;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryPage;
import dev.elifian.journal.common.client.gui.photo.PhotoTray;
import dev.elifian.journal.common.client.photo.ClientPhotos.InventoryPhoto;
import dev.elifian.journal.common.config.ChoiceSetting;
import dev.elifian.journal.common.config.Toggle;
import dev.elifian.journal.common.module.JournalModule;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class BestiarySection extends CatalogSection<BestiaryEntry, Optional<ResourceLocation>> {

    public static final ResourceLocation ID = WanderersJournal.id("bestiary");

    private static final CatalogQuery.Facets<BestiaryEntry> FACETS = new CatalogQuery.Facets<>() {

        @Override
        public boolean named(BestiaryEntry entry, String text) {
            return CatalogQuery.mentions(ClientBestiary.name(entry), text) || entry.drops().stream().anyMatch(drop -> BuiltInRegistries.ITEM.getOptional(drop).filter(item -> CatalogQuery.mentions(Component.translatable(item.getDescriptionId()).getString(), text)).isPresent());
        }

        @Override
        public ResourceLocation id(BestiaryEntry entry) {
            return entry.entity();
        }

        @Override
        public boolean tagged(BestiaryEntry entry, String text) {
            return BuiltInRegistries.ENTITY_TYPE.getHolder(entry.entity()).filter(holder -> CatalogQuery.tagged(holder, text)).isPresent();
        }

        @Override
        public String description(BestiaryEntry entry) {
            return I18n.get(entry.description());
        }
    };

    public BestiarySection() {
        super("bestiary");
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component title() {
        return WanderersJournal.text("section.bestiary");
    }

    @Override
    public boolean shown() {
        return ClientModules.enabled(JournalModule.BESTIARY);
    }

    @Override
    int revision() {
        return ClientBestiary.CATALOG.revision();
    }

    @Override
    List<BestiaryEntry> found() {
        return ClientBestiary.CATALOG.found();
    }

    @Override
    List<BestiaryEntry> missing() {
        return ClientBestiary.CATALOG.missing();
    }

    @Override
    List<ChapterRow<Optional<ResourceLocation>>> chapters() {
        return ClientBestiary.CATALOG.progress().stream().map(row -> new ChapterRow<>(row.chapter(), chapterName(row.chapter()), row.found(), row.total())).toList();
    }

    @Override
    ResourceLocation hatchChapter(Optional<ResourceLocation> dimension) {
        return dimension.orElse(BestiaryCatalog.OTHER_CHAPTER);
    }

    @Override
    @Nullable ResourceLocation hatchDimension(Optional<ResourceLocation> dimension) {
        return dimension.orElse(null);
    }

    @Override
    boolean inChapter(BestiaryEntry entry, Optional<ResourceLocation> dimension) {
        return dimension.map(entry.dimensions()::contains).orElseGet(entry.dimensions()::isEmpty);
    }

    @Override
    ChoiceSetting<BestiarySort> sort() {
        return ClientSettings.BESTIARY_SORT;
    }

    @Override
    Toggle hideUnknown() {
        return ClientSettings.BESTIARY_HIDE_UNKNOWN;
    }

    @Override
    CatalogQuery.Facets<BestiaryEntry> facets() {
        return FACETS;
    }

    @Override
    ResourceLocation key(BestiaryEntry entry) {
        return entry.entity();
    }

    @Override
    Component name(BestiaryEntry entry) {
        return BestiaryArt.name(entry.entity());
    }

    @Override
    Optional<BestiaryPage.Sketch> sketch(BestiaryEntry entry, Area area, boolean known) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(entry.entity()).map(type -> new BestiaryPage.Portrait(area, type, known ? ClientBestiary.look(entry.entity()) : ClientBestiary.NO_LOOK, known));
    }

    @Override
    void renderEntry(GuiGraphics graphics, Font font, Area page, BestiaryEntry entry, int ax, int ay, List<BestiaryPage.Sketch> sketches) {
        renderFrame(graphics, BestiaryPage.frame(page), entry, ax, ay, sketches);
        BestiaryPage.render(graphics, font, page, entry, ax, ay, tip, sketches);
    }

    @Override
    ItemStack photo(BestiaryEntry entry) {
        return ClientBestiary.CATALOG.photo(entry.entity());
    }

    @Override
    void detach(ResourceLocation entity) {
        ClientBestiary.detach(entity);
    }

    @Override
    PhotoTray.Target photosOf(BestiaryEntry entry) {
//#if MC >= 26.1
        //$$ EntityType<?> wanted = BuiltInRegistries.ENTITY_TYPE.getValue(entry.entity());
//#else
        EntityType<?> wanted = BuiltInRegistries.ENTITY_TYPE.get(entry.entity());
//#endif
        Component title = WanderersJournal.text("photos.title_for", name(entry));
        return PhotoTray.Target.single(title, text("picker.none_for"),
                photo -> photo.depicted().contains(wanted) ? List.of(choice(photo, wanted)) : List.of());
    }

    @Override
    PhotoTray.Target anyPhotos() {
        return PhotoTray.Target.batch(WanderersJournal.text("photos.title"), text("picker.none"), BestiarySection::choices,
                entity -> !ClientBestiary.CATALOG.photo(entity).isEmpty());
    }

    private static List<PhotoTray.Choice> choices(InventoryPhoto photo) {
        return photo.depicted().stream().filter(type -> ClientBestiary.CATALOG.entry(EntityType.getKey(type)) != null).map(type -> choice(photo, type)).toList();
    }

    private static PhotoTray.Choice choice(InventoryPhoto photo, EntityType<?> type) {
        ResourceLocation entity = EntityType.getKey(type);
        return new PhotoTray.Choice(entity, type.getDescription(), () -> ClientBestiary.attach(photo.slot(), photo.index(), entity));
    }

    private static Component chapterName(Optional<ResourceLocation> dimension) {
        return dimension.map(BestiaryPage::dimension).orElseGet(() -> WanderersJournal.text("bestiary.progress_other"));
    }
}
