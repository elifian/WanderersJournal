package dev.elifian.journal.common.client.gui.bestiary;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.BestiaryEntry;
import dev.elifian.journal.common.api.BestiaryField;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.ButtonStyle;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalScreen;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.MarkerText;
import dev.elifian.journal.common.client.gui.PixelArt;
import dev.elifian.journal.common.client.gui.photo.PhotoArt;
import dev.elifian.journal.common.client.gui.photo.PhotoPeel;
import dev.elifian.journal.common.client.photo.ClientPhotos;
import dev.elifian.journal.common.find.FindEntry;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class BestiaryPage {

    public static final int FRAME = 90;
    public static final Component ATTACH_TIP = WanderersJournal.text("photos.attach_tip");

    private static final int BLOCK_GAP = 4;
    private static final int DROP_PITCH = 18;
    private static final int DROP_SIZE = 16;
    private static final int MAX_DANGER = 5;
    private static final int MIN_DESCRIPTION_LINES = 3;
    private static final int STAT_GAP = 8;
    private static final int ATTACK = 9;
    private static final ResourceLocation ATTACK_ICON = WanderersJournal.id("textures/gui/journal/bestiary/attack.png");
    private static final Component SHOW_BIOMES = WanderersJournal.text("bestiary.show_biomes");

    private BestiaryPage() {
    }

    public static Area frame(Area page) {
        return new Area(page.x() + (page.width() - FRAME) / 2, page.y(), FRAME, FRAME);
    }

    public static Area mounted(Area frame) {
        Area resting = PhotoPeel.resting(frame);
        int mount = BestiaryArt.MOUNT;
        return new Area(resting.x() + mount, resting.y() + mount, resting.width() - 2 * mount, resting.height() - 2 * mount);
    }

    public static void renderFrame(GuiGraphics graphics, Area frame, ItemStack photo, ResourceLocation key, Optional<Sketch> sketch, int ax, int ay, BestiaryTip tip, PhotoPeel peel, List<Sketch> sketches, boolean dropping, Runnable attach) {
        if (!photo.isEmpty()) {
            peel.render(graphics, frame, photo, key, ax, ay, tip);
            return;
        }
        float tilt = PhotoPeel.tilt(key);
        if (tiltedMount(graphics, PhotoPeel.resting(frame), tilt, dropping, attach)) tip.show(ATTACH_TIP);
        sketch.ifPresent(sketches::add);
        PhotoArt.corners(graphics, frame, PhotoPeel.SIZE, tilt);
    }

    private static boolean tiltedMount(GuiGraphics graphics, Area mount, float degrees, boolean dropping, Runnable attach) {
        graphics.pose().pushPose();
        JournalGui.translate(graphics, mount.x() + mount.width() / 2.0f, mount.y() + mount.height() / 2.0f);
        JournalGui.rotate(graphics, degrees);
        Area centered = new Area(-mount.width() / 2, -mount.height() / 2, mount.width(), mount.height());
        BestiaryArt.mount(graphics, centered);
        boolean hovered = ClientPhotos.available() && JournalGui.controls().button(graphics, centered, attach);
        if (hovered || dropping) ButtonStyle.HOVER_FRAME.draw(graphics, centered);
        graphics.pose().popPose();
        return hovered;
    }

    public static void render(GuiGraphics graphics, Font font, Area page, BestiaryEntry entry, int ax, int ay, BestiaryTip tip, List<Sketch> sketches) {
        int bottom = renderHeader(graphics, font, page, frame(page), entry, ax, ay, tip);
        renderBody(graphics, font, page, bottom + 6, entry, ax, ay, tip, sketches);
    }

    private static int renderHeader(GuiGraphics graphics, Font font, Area page, Area frame, BestiaryEntry entry, int ax, int ay, BestiaryTip tip) {
        int y = renderName(graphics, font, page, BestiaryArt.name(entry.entity()), frame.bottom() + 4, ax, ay, tip);
        int danger = Math.clamp(entry.danger(), 0, MAX_DANGER);
        String health = number(entry.health());
        String attack = number(entry.attack());
        int pipsWidth = MAX_DANGER * BestiaryArt.SKULL_PITCH - (BestiaryArt.SKULL_PITCH - BestiaryArt.SKULL);
        int healthWidth = BestiaryArt.HEART + 2 + font.width(health);
        int attackWidth = ATTACK + 2 + font.width(attack);
        int x = page.x() + (page.width() - (pipsWidth + STAT_GAP + healthWidth + STAT_GAP + attackWidth)) / 2;
        int pipsY = y + (BestiaryArt.HEART - BestiaryArt.SKULL) / 2;
        for (int i = 0; i < MAX_DANGER; i++) {
            BestiaryArt.skull(graphics, x + i * BestiaryArt.SKULL_PITCH, pipsY, i < danger);
        }
        if (new Area(x, pipsY, pipsWidth, BestiaryArt.SKULL).contains(ax, ay)) {
            tip.show(WanderersJournal.text("bestiary.danger", danger, MAX_DANGER));
        }
        x += pipsWidth + STAT_GAP;
        BestiaryArt.heart(graphics, x, y);
        graphics.drawString(font, health, x + BestiaryArt.HEART + 2, y + 1, JournalPalette.INK, false);
        if (new Area(x, y, healthWidth, BestiaryArt.HEART).contains(ax, ay)) {
            tip.show(WanderersJournal.text("bestiary.health", health));
        }
        x += healthWidth + STAT_GAP;
        PixelArt.inked(ClientSettings.INKED_ATTACK.on());
        JournalSprites.art(graphics, ATTACK_ICON, x, y, ATTACK, ATTACK, 0, 0, ATTACK, ATTACK);
        PixelArt.inked(false);
        graphics.drawString(font, attack, x + ATTACK + 2, y + 1, JournalPalette.INK, false);
        if (new Area(x, y, attackWidth, BestiaryArt.HEART).contains(ax, ay)) {
            tip.show(WanderersJournal.text("bestiary.attack", attack));
        }
        return y + BestiaryArt.HEART;
    }

    private static void renderBody(GuiGraphics graphics, Font font, Area page, int top, BestiaryEntry entry, int ax, int ay, BestiaryTip tip, List<Sketch> sketches) {
        int width = page.width();
        int bottom = page.bottom();
        int line = font.lineHeight;
        int drops = entry.drops().isEmpty() ? 0 : BLOCK_GAP + DROP_SIZE;
        int fields = fieldsHeight(entry, width);
        Component weak = traits(entry, true);
        Component immune = traits(entry, false);
        int traitLines = (weak == null ? 0 : 1) + (immune == null ? 0 : 1);
        int biomeLines = entry.biomes().isEmpty() ? 0 : 2;
        int descriptionLines = descriptionLines(bottom - top, line, biomeLines + traitLines, entry, drops, fields);
        if (descriptionLines < MIN_DESCRIPTION_LINES && fields > 0) {
            fields = 0;
            descriptionLines = descriptionLines(bottom - top, line, biomeLines + traitLines, entry, drops, fields);
        }
        if (descriptionLines < MIN_DESCRIPTION_LINES && biomeLines > 1) {
            biomeLines = 1;
            descriptionLines = descriptionLines(bottom - top, line, biomeLines + traitLines, entry, drops, fields);
        }
        BestiaryArt.Lines biomes = biomeLines == 0 ? null : BestiaryArt.lines(font, biomesText(entry), width, biomeLines);
        BestiaryArt.Lines dimensions = entry.dimensions().isEmpty() ? null : BestiaryArt.lines(font, dimensionsText(entry), width, 1);
        BestiaryArt.Lines unknown = biomes == null && dimensions == null ? BestiaryArt.lines(font, WanderersJournal.text("bestiary.habitat_unknown"), width, 1) : null;
        Component description = description(entry);
        BestiaryArt.Lines text = BestiaryArt.lines(font, description, width, Math.max(1, descriptionLines));
        BestiaryArt.draw(graphics, font, text, page.x(), top, JournalPalette.INK);
        Area textArea = new Area(page.x(), top, width, text.lines().size() * line);
        if (text.clipped() && textArea.contains(ax, ay)) tip.show(description);
        int y = top + textArea.height() + BLOCK_GAP;
        y = renderHabitat(graphics, font, page.x(), y, width, entry, biomes, dimensions, unknown, ax, ay, tip);
        if (weak != null) y = renderLine(graphics, font, page.x(), y, width, weak, ax, ay, tip);
        if (immune != null) y = renderLine(graphics, font, page.x(), y, width, immune, ax, ay, tip);
        if (drops > 0) y = renderDrops(graphics, font, page.x(), y + BLOCK_GAP, width, entry, ax, ay, tip, sketches);
        if (fields > 0) renderFields(graphics, page.x(), y + BLOCK_GAP, width, bottom, entry, ax, ay);
    }

    private static int descriptionLines(int available, int line, int infoLines, BestiaryEntry entry, int drops, int fields) {
        int habitat = line * (infoLines + (entry.dimensions().isEmpty() ? 0 : 1) + (entry.biomes().isEmpty() && entry.dimensions().isEmpty() ? 1 : 0));
        return (available - BLOCK_GAP - BLOCK_GAP - habitat - drops - fields) / line;
    }

    private static void showBiomes(BestiaryEntry entry) {
        JournalSounds.page();
        JournalScreen.showBiomesOnMap(entry.biomes(), BestiaryArt.name(entry.entity()));
    }

    private static @Nullable Component traits(BestiaryEntry entry, boolean weakness) {
        List<Component> named = entry.traits().stream().filter(trait -> trait.weakness() == weakness).<Component>map(trait -> Component.translatable(trait.translationKey())).toList();
        if (named.isEmpty()) return null;
        return WanderersJournal.text(weakness ? "bestiary.weak" : "bestiary.immune", ComponentUtils.formatList(named, BestiaryArt.LIST_SEPARATOR));
    }

    public static int renderName(GuiGraphics graphics, Font font, Area page, Component name, int y, int ax, int ay, BestiaryTip tip) {
        BestiaryArt.Lines title = BestiaryArt.lines(font, name, page.width(), 1);
        FormattedCharSequence line = title.lines().getFirst();
        int nameX = page.x() + (page.width() - font.width(line)) / 2;
        graphics.drawString(font, line, nameX, y, JournalPalette.INK, false);
        if (title.clipped() && new Area(nameX, y, font.width(line), font.lineHeight).contains(ax, ay)) tip.show(name);
        return y + font.lineHeight + 2;
    }

    private static int renderLine(GuiGraphics graphics, Font font, int x, int y, int width, Component text, int ax, int ay, BestiaryTip tip) {
        BestiaryArt.Lines lines = BestiaryArt.lines(font, text, width, 1);
        BestiaryArt.draw(graphics, font, lines, x, y, JournalPalette.INK);
        if (lines.clipped() && new Area(x, y, width, font.lineHeight).contains(ax, ay)) tip.show(text);
        return y + font.lineHeight;
    }

    private static int renderHabitat(GuiGraphics graphics, Font font, int x, int y, int width, BestiaryEntry entry, BestiaryArt.Lines biomes, BestiaryArt.Lines dimensions, BestiaryArt.Lines unknown, int ax, int ay, BestiaryTip tip) {
        int start = y;
        if (biomes != null) {
            Area area = new Area(x, y, width, biomes.lines().size() * font.lineHeight);
            boolean hovered = JournalGui.controls().button(graphics, area, () -> showBiomes(entry));
            BestiaryArt.draw(graphics, font, biomes, x, y, hovered ? JournalPalette.INK_SOFT : JournalPalette.INK);
            if (hovered) {
                tip.showLines(biomes.clipped() ? List.of(biomesText(entry), SHOW_BIOMES) : List.of(SHOW_BIOMES));
            }
            y += area.height();
        }
        if (dimensions != null) {
            BestiaryArt.draw(graphics, font, dimensions, x, y, JournalPalette.INK);
            Area area = new Area(x, y, width, dimensions.lines().size() * font.lineHeight);
            if (dimensions.clipped() && area.contains(ax, ay)) tip.show(dimensionsText(entry));
            y += area.height();
        }
        if (unknown != null) {
            BestiaryArt.draw(graphics, font, unknown, x, y, JournalPalette.INK_FADED);
            y += font.lineHeight;
        }
        return Math.max(y, start);
    }

    private static int renderDrops(GuiGraphics graphics, Font font, int x, int y, int width, BestiaryEntry entry, int ax, int ay, BestiaryTip tip, List<Sketch> sketches) {
        Component label = WanderersJournal.text("bestiary.drops");
        int labelWidth = font.width(label) + 4;
        graphics.drawString(font, label, x, y + (DROP_SIZE - font.lineHeight) / 2 + 1, JournalPalette.INK_SOFT, false);
        x += labelWidth;
        width -= labelWidth;
        List<ResourceLocation> drops = entry.drops();
        int capacity = Math.max(1, (width + DROP_PITCH - DROP_SIZE) / DROP_PITCH);
        int shown = drops.size() > capacity ? capacity - 1 : drops.size();
        for (int i = 0; i < shown; i++) {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(drops.get(i)));
            int cellX = x + i * DROP_PITCH;
            if (ClientSettings.INKED_DROPS.on()) {
                sketches.add(new Drop(new Area(cellX, y, DROP_SIZE, DROP_SIZE), stack));
            } else {
                graphics.renderFakeItem(stack, cellX, y);
            }
            if (new Area(cellX, y, DROP_SIZE, DROP_SIZE).contains(ax, ay)) tip.show(stack);
        }
        if (shown < drops.size()) {
            int cellX = x + shown * DROP_PITCH;
            Component more = Component.literal("+" + (drops.size() - shown));
            graphics.drawString(font, more, cellX + (DROP_SIZE - font.width(more)) / 2, y + (DROP_SIZE - font.lineHeight) / 2 + 1, JournalPalette.INK_SOFT, false);
            if (new Area(cellX, y, DROP_SIZE, DROP_SIZE).contains(ax, ay)) {
                tip.show(drops.subList(shown, drops.size()).stream().map(id -> new ItemStack(BuiltInRegistries.ITEM.get(id))).toList());
            }
        }
        return y + DROP_SIZE;
    }

    private static void renderFields(GuiGraphics graphics, int x, int y, int width, int bottom, BestiaryEntry entry, int ax, int ay) {
        for (BestiaryField field : JournalApi.bestiaryFields()) {
            int height = field.height(entry, width);
            if (y + height > bottom) return;
            field.render(graphics, entry, x, y, width, ax, ay);
            y += height + BLOCK_GAP;
        }
    }

    private static int fieldsHeight(BestiaryEntry entry, int width) {
        int total = 0;
        for (BestiaryField field : JournalApi.bestiaryFields()) total += BLOCK_GAP + field.height(entry, width);
        return total;
    }

    private static Component description(BestiaryEntry entry) {
        return Language.getInstance().has(entry.description()) ? Component.translatable(entry.description()) : WanderersJournal.text("bestiary.no_notes");
    }

    public static Component dimension(ResourceLocation id) {
        return MarkerText.dimension(ResourceKey.<Level>create(Registries.DIMENSION, id));
    }

    private static Component biomesText(BestiaryEntry entry) {
        return WanderersJournal.text("bestiary.biomes", ComponentUtils.formatList(entry.biomes(), BestiaryArt.LIST_SEPARATOR, BestiaryArt::biome));
    }

    private static Component dimensionsText(BestiaryEntry entry) {
        return WanderersJournal.text("bestiary.dimensions", ComponentUtils.formatList(entry.dimensions(), BestiaryArt.LIST_SEPARATOR, BestiaryPage::dimension));
    }

    private static String number(float value) {
        return value == Math.rint(value) ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.1f", value);
    }

    public sealed interface Sketch permits Portrait, Drop, Scene {

        Area area();

        void draw(GuiGraphics graphics, BestiaryPortraits portraits, Area screen);
    }

    public record Portrait(Area area, EntityType<?> type, CompoundTag look, boolean known) implements Sketch {

        @Override
        public void draw(GuiGraphics graphics, BestiaryPortraits portraits, Area screen) {
            portraits.draw(graphics, screen, screen.width() / (float) area.width(), type, look, known);
        }
    }

    public record Drop(Area area, ItemStack stack) implements Sketch {

        @Override
        public void draw(GuiGraphics graphics, BestiaryPortraits portraits, Area screen) {
            portraits.drawItem(graphics, screen, stack);
        }
    }

    public record Scene(Area area, List<FindEntry.Placed> picture, boolean known) implements Sketch {

        @Override
        public void draw(GuiGraphics graphics, BestiaryPortraits portraits, Area screen) {
            portraits.drawScene(graphics, screen, picture, known);
        }
    }
}
