package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.mixin.client.FontAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.client.gui.GlyphSource;
//$$ import net.minecraft.network.chat.FontDescription;
//#else
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.network.chat.Style;
//#endif

public final class JournalFonts {

    private static final Font FONT = new JournalFont(JournalFonts::fontSet);
    private static final Font PLAIN = new JournalFont(JournalFonts::vanillaFontSet);
    private static ResourceLocation typeface = JournalTypeface.PIXEL.id();
    private static @Nullable ResourceLocation font;
    private static int revision;

    private JournalFonts() {
    }

    public static Font font() {
        return FONT;
    }

    /** Vanilla typefaces, drawn like the rest of the journal's text. */
    public static Font plain() {
        return PLAIN;
    }

    public static int revision() {
        return revision;
    }

    public static void setTypeface(ResourceLocation id) {
        if (id.equals(typeface)) return;
        typeface = id;
        refresh();
    }

    static void refresh() {
        font = null;
        revision++;
    }

//#if MC >= 26.1
    //$$ private static GlyphSource fontSet(ResourceLocation id) {
//#else
    private static FontSet fontSet(ResourceLocation id) {
//#endif
        if (font == null) font = Typefaces.get(typeface).font();
        return vanillaFontSet(id.equals(Style.DEFAULT_FONT) ? font : id);
    }

//#if MC >= 26.1
    //$$ private static GlyphSource vanillaFontSet(ResourceLocation id) {
        //$$ return ((FontAccessor) Minecraft.getInstance().font).wanderersJournal$provider().glyphs(new FontDescription.Resource(id));
    //$$ }
//#else
    private static FontSet vanillaFontSet(ResourceLocation id) {
        return ((FontAccessor) Minecraft.getInstance().font).wanderersJournal$fonts().apply(id);
    }
//#endif
}
