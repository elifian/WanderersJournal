package dev.elifian.journal.common.api;

/** ARGB colours of the journal art, for sections, overlays and bestiary fields that should match it. */
public final class JournalPalette {

    public static final int INK = 0xFF2E2021;
    public static final int INK_SOFT = 0xFF5B373A;
    public static final int INK_FADED = 0x802E2021;
    public static final int PAPER = 0xFFF9EDDA;
    public static final int LEATHER = 0xFF5B2B2B;
    /** Red ink for invalid input and costs the player cannot pay. */
    public static final int INK_RED = 0xFFA0302A;
    /** Translucent paper behind labels drawn over the map or the world. */
    public static final int PAPER_VEIL = 0xB0000000 | PAPER & 0xFFFFFF;

    private JournalPalette() {
    }
}
