package dev.elifian.journal.common.api;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Something drawn over the map tiles, such as markers or players. Client side only. */
public interface MapOverlay {

    /** Draws in screen coordinates, clipped to the projection's area; {@code partialTick} is the fraction of the current client tick. Scraps and exported pieces pass no pointer and a partial tick of 1. */
    void render(GuiGraphics graphics, MapProjection projection, int mouseX, int mouseY, float partialTick);

    /** Draws on the tiles themselves, right after them and before paper wear, margin notes, highlights and every overlay's {@link #render}; same coordinates and clip as {@link #render}. */
    default void renderGround(GuiGraphics graphics, MapProjection projection, float partialTick) {
    }

    /** The tooltip lines under the cursor, or none; the map shows the lines of the last overlay that returns any. */
    default List<Component> tooltip(MapProjection projection, int mouseX, int mouseY) {
        return List.of();
    }

    /** Whether the overlay consumed a click on the journal map; the minimap never forwards clicks. */
    default boolean mouseClicked(MapProjection projection, double mouseX, double mouseY, int button) {
        return false;
    }

    /** Called before the tiles are drawn, to make room for the overlay on busy terrain; coordinates are screen coordinates. */
    default void clearings(MapProjection projection, Clearings clearings) {
    }

    interface Clearings {

        /** Every drawn object of the tiles (tree, tuft, wave) that reaches into the circle is removed whole; walls stay. The radius is taken at the zoom the map settles on, so the clearing holds still while the zoom animates. */
        void around(float x, float y, float radius);

        /** Like {@link #around}, for a rectangle centred on the point and turned clockwise by {@code degrees}; its size is taken as drawn now, for text that scales with the map. */
        void rect(float x, float y, float width, float height, float degrees);

        /** Cuts the opaque shape of a square icon, grown by {@code outline} on every side, out of the tiles, walls included. */
        void cutout(ResourceLocation icon, float x, float y, float size, float outline);
    }
}
