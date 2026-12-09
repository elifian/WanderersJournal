package dev.elifian.journal.common.api;

/** Which picture a {@link MapProjection} draws. */
public enum MapKind {
    /** The map page of the journal; the only kind that forwards the pointer and clicks. */
    JOURNAL,
    /** The minimap on the HUD; {@link MapProjection#compact} is true. */
    MINIMAP,
    /** The picture of a map scrap, drawn once from a snapshot and cached; live state drawn here stays frozen until the picture is redrawn. */
    SCRAP,
    /** A piece of a map exported to an image file. */
    EXPORT
}
