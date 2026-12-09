package dev.elifian.journal.common.client.marker;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.ButtonState;
import dev.elifian.journal.common.client.gui.JournalButton;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalIcon;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.gui.PixelArt;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
//#if MC >= 26.1
//#else
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
//#endif

public final class MarkerArt {

    public static final int CHECKBOX = JournalIcon.SIZE;
    static final JournalButton.Art RIBBON_BACK = (graphics, button) -> arrow(graphics, button, true);
    static final JournalButton.Art RIBBON_FORWARD = (graphics, button) -> arrow(graphics, button, false);

    private static final NineSlice PANEL = NineSlice.art("frames/popup", 24, 8, NineSlice.Fill.STRETCH);
    private static final ResourceLocation POINTER = WanderersJournal.id("textures/gui/journal/frames/pointer.png");
    private static final ResourceLocation RIBBON_ARROWS = WanderersJournal.id("textures/gui/journal/buttons/ribbon_arrows.png");
    private static final ResourceLocation UNDERLINE = WanderersJournal.id("textures/gui/journal/frames/underline.png");
    private static final ResourceLocation UNDERLINE_FADED = WanderersJournal.id("textures/gui/journal/frames/underline_faded.png");
    private static final int POINTER_WIDTH = 9;
    private static final int POINTER_HEIGHT = 8;
    private static final int POINTER_ROWS = 4;
    private static final int ARROW_WIDTH = 4;
    private static final int ARROW_HEIGHT = 7;
    private static final int UNDERLINE_LENGTH = 30;
    private static final int UNDERLINE_HEIGHT = 2;
    private static final String TEXT_GLYPH = "Aa";
    private static final int GLYPH_HEIGHT = 7;
    private static final int LETTER_SPACING = 2;
    private static final int BOOKMARK_WIDTH = 5;
    private static final int BOOKMARK_HEIGHT = 9;

    private MarkerArt() {
    }

    static int border() {
        return PANEL.borderWidth();
    }

    public static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        PANEL.draw(graphics, x, y, width, height);
    }

    static void pointer(GuiGraphics graphics, int panelX, int panelY, int panelWidth, int panelHeight, int tipX, boolean below) {
        int y = below ? panelY - POINTER_ROWS : panelY + panelHeight - PANEL.borderWidth();
        JournalSprites.art(graphics, POINTER, tipX - POINTER_WIDTH / 2, y, POINTER_WIDTH, POINTER_HEIGHT, below ? 0 : POINTER_WIDTH, 0, POINTER_WIDTH * 2, POINTER_HEIGHT);
    }

    private static void arrow(GuiGraphics graphics, JournalButton button, boolean pointsLeft) {
        Area area = button.area();
        int x = area.x() + area.width() / 2 - (pointsLeft ? ARROW_WIDTH : 0);
        JournalSprites.art(graphics, RIBBON_ARROWS, x, area.y() + area.height() / 2 - ARROW_HEIGHT / 2, ARROW_WIDTH, ARROW_HEIGHT, pointsLeft ? 0 : ARROW_WIDTH, button.state().ordinal() * ARROW_HEIGHT, ARROW_WIDTH * 2, ARROW_HEIGHT * ButtonState.values().length);
    }

    public static void checkbox(GuiGraphics graphics, JournalButton row, boolean checked) {
        Area box = new Area(row.area().x(), row.area().y(), CHECKBOX, CHECKBOX);
        (checked ? JournalIcon.CONFIRM : JournalIcon.UNCHECKED).framed().draw(graphics, row.at(box));
    }

    public static void pin(GuiGraphics graphics, JournalButton button) {
        button.drawFrame(graphics);
        Area face = button.area();
        int x = face.x() + (face.width() - BOOKMARK_WIDTH) / 2;
        int y = face.y() + (face.height() - BOOKMARK_HEIGHT) / 2;
        int colour = button.enabled() ? JournalPalette.INK : JournalPalette.INK_FADED;
        graphics.fill(x, y, x + 1, y + BOOKMARK_HEIGHT, colour);
        graphics.fill(x + BOOKMARK_WIDTH - 1, y, x + BOOKMARK_WIDTH, y + BOOKMARK_HEIGHT, colour);
        graphics.fill(x + 1, y + BOOKMARK_HEIGHT - 3, x + 2, y + BOOKMARK_HEIGHT - 2, colour);
        graphics.fill(x + BOOKMARK_WIDTH - 2, y + BOOKMARK_HEIGHT - 3, x + BOOKMARK_WIDTH - 1, y + BOOKMARK_HEIGHT - 2, colour);
        graphics.fill(x + 2, y + BOOKMARK_HEIGHT - 4, x + 3, y + BOOKMARK_HEIGHT - 3, colour);
        if (button.selected()) graphics.fill(x + 1, y, x + BOOKMARK_WIDTH - 1, y + BOOKMARK_HEIGHT - 3, colour);
        else graphics.fill(x + 1, y, x + BOOKMARK_WIDTH - 1, y + 1, colour);
    }

    public static void underline(GuiGraphics graphics, int x, int y, int width, boolean faded) {
        ResourceLocation texture = faded ? UNDERLINE_FADED : UNDERLINE;
        for (int pixel = x; pixel < x + width; pixel += UNDERLINE_LENGTH) {
            JournalSprites.art(graphics, texture, pixel, y, Math.min(UNDERLINE_LENGTH, x + width - pixel), UNDERLINE_HEIGHT, 0, 0, UNDERLINE_LENGTH, UNDERLINE_HEIGHT);
        }
    }

    public static int letteringColour(Optional<Integer> color) {
        return color.map(rgb -> 0xFF000000 | rgb).orElse(JournalPalette.INK);
    }

    public static void icon(GuiGraphics graphics, ResourceLocation icon, Optional<Integer> color, int x, int y, int size) {
        PixelArt.tint(color);
        JournalSprites.icon(graphics, icon, x, y, size);
        PixelArt.tint(Optional.empty());
    }

    public static void outlinedIcon(GuiGraphics graphics, ResourceLocation icon, Optional<Integer> color, int x, int y, int size) {
        PixelArt.tint(Optional.of(JournalPalette.PAPER & 0xFFFFFF));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) JournalSprites.icon(graphics, icon, x + dx, y + dy, size);
            }
        }
        icon(graphics, icon, color, x, y, size);
    }

    public static void centeredIcon(GuiGraphics graphics, ResourceLocation icon, Optional<Integer> color, Area face) {
        PixelArt.tint(color);
        JournalSprites.centeredIcon(graphics, icon, face);
        PixelArt.tint(Optional.empty());
    }

    public static void textGlyph(GuiGraphics graphics, Area area, int colour) {
        Font font = JournalFonts.plain();
        int scale = Math.max(1, area.height() / JournalSprites.ICON_SIZE);
        int width = (font.width(TEXT_GLYPH) - 1) * scale;
        graphics.pose().pushPose();
        JournalGui.translate(graphics, area.x() + (area.width() - width) / 2, area.y() + (area.height() - GLYPH_HEIGHT * scale) / 2);
        JournalGui.scale(graphics, scale, scale);
        graphics.drawString(font, TEXT_GLYPH, 0, 0, colour, false);
        graphics.pose().popPose();
    }

    static int letteringWidth(Font font, String text, boolean spaced) {
        int gaps = spaced ? text.codePointCount(0, text.length()) - 1 : 0;
        return font.width(text) - 1 + LETTER_SPACING * gaps;
    }

    static void lettering(GuiGraphics graphics, Font font, String text, int x, int y, int colour, boolean spaced) {
//#if MC < 26.1
        Matrix4f pose = graphics.pose().last().pose();
//#endif
        if (!spaced) {
//#if MC >= 26.1
            //$$ graphics.drawString(font, text, x, y, colour, false);
//#else
            font.drawInBatch(text, x, y, colour, false, pose, graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
//#endif
            return;
        }
        int letterX = x;
        for (int start = 0; start < text.length(); ) {
            int end = text.offsetByCodePoints(start, 1);
            String letter = text.substring(start, end);
//#if MC >= 26.1
            //$$ graphics.drawString(font, letter, letterX, y, colour, false);
//#else
            font.drawInBatch(letter, letterX, y, colour, false, pose, graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
//#endif
            letterX += font.width(letter) + LETTER_SPACING;
            start = end;
        }
    }
}
