package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
//#if MC >= 26.1
//#else
import com.mojang.blaze3d.systems.RenderSystem;
//#endif

public enum JournalIcon {
    CONFIRM("actions"),
    CANCEL("actions"),
    DELETE("actions"),
    SHOW_ON_MAP("actions"),
    EDIT("actions"),
    TARGET("actions"),
    PRIVATE("visibility"),
    TEAM("visibility"),
    PUBLIC("visibility"),
    SORT("actions"),
    DIMENSION_CURRENT("dimension"),
    DIMENSION_ALL("dimension"),
    BACK("actions"),
    UNCHECKED("checkbox"),
    UNDO("tools"),
    ERASER("tools"),
    PALETTE("tools");

    public static final int SIZE = 13;

    private static final int GLYPH = 9;
    private static final int STATES = ButtonState.values().length;
    private static final ResourceLocation FRAME = texture("frame");

    private final ResourceLocation glyph;
    private final JournalButton.Art framed = this::paintFramed;
    private final JournalButton.Art bare = this::paintGlyph;

    JournalIcon(String folder) {
        glyph = texture(folder + "/" + name().toLowerCase(Locale.ROOT));
    }

    public JournalButton.Art framed() {
        return framed;
    }

    public JournalButton.Art glyph() {
        return bare;
    }

    private void paintFramed(GuiGraphics graphics, JournalButton button) {
        Area area = button.area();
        int x = area.x() + (area.width() - SIZE) / 2;
        int y = area.y() + (area.height() - SIZE) / 2;
        JournalSprites.art(graphics, FRAME, x, y, SIZE, SIZE, 0, button.state().ordinal() * SIZE, SIZE, SIZE * STATES);
        paintGlyph(graphics, button);
    }

    private void paintGlyph(GuiGraphics graphics, JournalButton button) {
        button.drawSelectedFrame(graphics);
        Area area = button.area();
        int x = area.x() + (area.width() - GLYPH) / 2;
        int y = area.y() + (area.height() - GLYPH) / 2;
        JournalSprites.art(graphics, glyph, x, y, GLYPH, GLYPH, 0, button.state().ordinal() * GLYPH, GLYPH, GLYPH * STATES);
//#if MC < 26.1
        RenderSystem.disableBlend();
//#endif
    }

    private static ResourceLocation texture(String name) {
        return WanderersJournal.id("textures/gui/journal/buttons/" + name + ".png");
    }
}
