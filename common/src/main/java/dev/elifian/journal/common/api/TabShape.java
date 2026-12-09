package dev.elifian.journal.common.api;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.resources.ResourceLocation;

/**
 * A note tab outline; {@link TabEdge} picks where the tab sits. The texture is drawn at twice the art size
 * for a left-edge tab, mirrored on the right edge and turned on the top and bottom edges. {@code offsetX} is the cover-relative x of the sprite
 * and {@code iconLift} raises the icon in art pixels. Register a shape with {@link JournalApi#registerTabShape}, or ship it as
 * {@code assets/<namespace>/wanderers_journal/tab_shapes/<path>.json}.
 */
public record TabShape(ResourceLocation id, ResourceLocation texture, int offsetX, int iconLift) {

    public static final TabShape ROUND = builtIn("round", -11, 1);
    public static final TabShape NOTCH = builtIn("notch", -10, 1);
    public static final TabShape STRAIGHT = builtIn("straight", -10, 2);

    /** The registered shape with this id, or {@link #STRAIGHT} when there is none. */
    public static TabShape of(ResourceLocation id) {
        return TabShapes.get(id);
    }

    private static TabShape builtIn(String name, int offsetX, int iconLift) {
        return new TabShape(WanderersJournal.id(name), WanderersJournal.id("textures/gui/journal/tabs/" + name + ".png"), offsetX, iconLift);
    }
}
