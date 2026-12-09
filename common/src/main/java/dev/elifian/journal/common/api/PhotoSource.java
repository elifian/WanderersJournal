package dev.elifian.journal.common.api;

import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Teaches the journal which items are photographs and what they show. The query methods run on both sides, often per frame on the client, so they must be cheap and free of side effects. */
public interface PhotoSource {

    /** Whether the stack is a photograph of this source. */
    boolean accepts(ItemStack stack);

    /** The accepted photographs a carried stack holds: the stack itself, or every photograph of a pile kept as one item. Do not modify them. */
    default List<ItemStack> photographs(ItemStack stack) {
        return accepts(stack) ? List.of(stack) : List.of();
    }

    /** Takes photograph {@code index} of {@link #photographs} out of the stack in the slot and returns it. Server side only. */
    default ItemStack take(Inventory inventory, int slot, int index) {
        return inventory.getItem(slot).split(1);
    }

    /** Entity types visible in an accepted stack. */
    List<EntityType<?>> depicted(ItemStack stack);

    /** Where an accepted stack was shot from; empty when the photograph does not record it. */
    Optional<PhotoView> view(ItemStack stack);

    /** Draws the picture of an accepted stack into the square at the given position. Client side only. */
    void render(GuiGraphics graphics, ItemStack stack, int x, int y, int size);
}
