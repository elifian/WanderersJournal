package dev.elifian.journal.neoforge;

import dev.elifian.journal.common.item.JournalItem;
import net.minecraft.world.item.ItemStack;

public final class NeoForgeJournalItem extends JournalItem {

    public NeoForgeJournalItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }
}
