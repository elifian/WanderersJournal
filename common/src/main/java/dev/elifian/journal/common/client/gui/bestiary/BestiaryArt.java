package dev.elifian.journal.common.client.gui.bestiary;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.gui.PixelArt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;

public final class BestiaryArt {

    static final int HEART = 9;
    static final int SKULL = 7;
    static final int SKULL_PITCH = 9;
    public static final int MOUNT = 3;
    public static final Component LIST_SEPARATOR = Component.literal(", ");

    private static final int PLUS = 7;
    private static final int CORNER = 3;
    private static final int CORNER_SHEET = 6;
    private static final ResourceLocation HEART_ICON = texture("heart");
    private static final ResourceLocation DANGER_ICON = texture("danger");
    private static final ResourceLocation ATTACH_ICON = texture("attach");
    private static final ResourceLocation CORNERS = texture("corners");
    private static final NineSlice MOUNT_FRAME = NineSlice.ui("bestiary/mount");
    private static final String ELLIPSIS = "...";

    private BestiaryArt() {
    }

    private static ResourceLocation texture(String name) {
        return WanderersJournal.id("textures/gui/journal/bestiary/" + name + ".png");
    }

    public static Component name(ResourceLocation entity) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(entity).map(EntityType::getDescription).orElseGet(() -> Component.literal(entity.getPath()));
    }

    public static Component biome(ResourceLocation biome) {
        String key = "biome." + biome.getNamespace() + "." + biome.getPath().replace('/', '.');
        return Language.getInstance().has(key) ? Component.translatable(key) : Component.literal(biome.getPath());
    }

    public static void mount(GuiGraphics graphics, Area frame) {
        MOUNT_FRAME.draw(graphics, frame);
    }

    public static void attachSlot(GuiGraphics graphics, Font font, Area frame, boolean hovered) {
        mount(graphics, frame);
        corners(graphics, frame);
        glyph(graphics, ATTACH_ICON, frame.x() + (frame.width() - PLUS) / 2, frame.y() + frame.height() / 2 - 16, PLUS, hovered ? 1 : 0);
        int colour = hovered ? JournalPalette.INK : JournalPalette.INK_SOFT;
        Lines label = lines(font, WanderersJournal.text("bestiary.attach"), frame.width() - 2 * MOUNT - 4, 3);
        int y = frame.y() + frame.height() / 2 - 3;
        for (FormattedCharSequence line : label.lines()) {
            graphics.drawString(font, line, frame.x() + (frame.width() - font.width(line)) / 2, y, colour, false);
            y += font.lineHeight;
        }
    }

    public static void corners(GuiGraphics graphics, Area frame) {
        int inset = MOUNT - 1;
        int far = CORNER_SHEET - CORNER;
        JournalSprites.art(graphics, CORNERS, frame.x() + inset, frame.y() + inset, CORNER, CORNER, 0, 0, CORNER_SHEET, CORNER_SHEET);
        JournalSprites.art(graphics, CORNERS, frame.right() - inset - CORNER, frame.y() + inset, CORNER, CORNER, far, 0, CORNER_SHEET, CORNER_SHEET);
        JournalSprites.art(graphics, CORNERS, frame.x() + inset, frame.bottom() - inset - CORNER, CORNER, CORNER, 0, far, CORNER_SHEET, CORNER_SHEET);
        JournalSprites.art(graphics, CORNERS, frame.right() - inset - CORNER, frame.bottom() - inset - CORNER, CORNER, CORNER, far, far, CORNER_SHEET, CORNER_SHEET);
    }

    public static void skull(GuiGraphics graphics, int x, int y, boolean filled) {
        PixelArt.inked(ClientSettings.INKED_DANGER.on());
        glyph(graphics, DANGER_ICON, x, y, SKULL, filled ? 0 : 1);
        PixelArt.inked(false);
    }

    public static void heart(GuiGraphics graphics, int x, int y) {
        PixelArt.inked(ClientSettings.INKED_HEALTH.on());
        JournalSprites.art(graphics, HEART_ICON, x, y, HEART, HEART, 0, 0, HEART, HEART);
        PixelArt.inked(false);
    }

    private static void glyph(GuiGraphics graphics, ResourceLocation texture, int x, int y, int size, int variant) {
        JournalSprites.art(graphics, texture, x, y, size, size, variant * size, 0, size * 2, size);
    }

    public static Lines lines(Font font, Component text, int width, int maxLines) {
        List<FormattedText> split = font.getSplitter().splitLines(text, width, Style.EMPTY);
        boolean clipped = split.size() > maxLines;
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (int i = 0; i < Math.min(maxLines, split.size()); i++) {
            FormattedText line = split.get(i);
            if (clipped && i == maxLines - 1) {
                line = FormattedText.composite(font.substrByWidth(line, width - font.width(ELLIPSIS)), FormattedText.of(ELLIPSIS));
            }
            lines.add(Language.getInstance().getVisualOrder(line));
        }
        return new Lines(lines, clipped);
    }

    public static void draw(GuiGraphics graphics, Font font, Lines lines, int x, int y, int colour) {
        for (FormattedCharSequence line : lines.lines()) {
            graphics.drawString(font, line, x, y, colour, false);
            y += font.lineHeight;
        }
    }

    public record Lines(List<FormattedCharSequence> lines, boolean clipped) {
    }
}
