package dev.elifian.journal.common.item;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
//#if MC < 26.1
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingBookCategory;
//#endif

public final class MapCopyRecipe extends CustomRecipe {

//#if MC >= 26.1
    //$$ public static final MapCopyRecipe INSTANCE = new MapCopyRecipe();
//#endif

    @Override
    public boolean matches(CraftingInput input, Level level) {
        boolean journal = false;
        boolean map = false;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) continue;
            if (stack.is(Items.MAP) && !map) map = true;
            else if (JournalItems.isJournal(stack) && !journal) journal = true;
            else return false;
        }
        return journal && map;
    }

    @Override
//#if MC >= 26.1
    //$$ public ItemStack assemble(CraftingInput input) {
//#else
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
//#endif
        return new ItemStack(JournalItems.mapCopyItem());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (JournalItems.isJournal(stack)) remaining.set(slot, stack.copyWithCount(1));
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<MapCopyRecipe> getSerializer() {
        return JournalItems.mapCopyRecipe();
    }

//#if MC < 26.1
    public MapCopyRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }
//#endif
}
