package dev.elifian.journal.common.item;

import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
//#if MC < 26.1
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingBookCategory;
//#endif

public final class JournalCompassRecipe extends CustomRecipe {

//#if MC >= 26.1
    //$$ public static final JournalCompassRecipe INSTANCE = new JournalCompassRecipe();
//#endif

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return JournalModules.enabled(JournalModule.COMPASS) && !journalToUpgrade(input).isEmpty();
    }

    @Override
//#if MC >= 26.1
    //$$ public ItemStack assemble(CraftingInput input) {
//#else
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
//#endif
        return JournalItems.withCompass(journalToUpgrade(input));
    }

    @Override
    public RecipeSerializer<JournalCompassRecipe> getSerializer() {
        return JournalItems.compassRecipe();
    }

    private static ItemStack journalToUpgrade(CraftingInput input) {
        ItemStack journal = ItemStack.EMPTY;
        boolean compass = false;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) continue;
            if (stack.is(JournalItems.COMPASSES) && !compass) {
                compass = true;
            } else if (JournalItems.isJournal(stack) && !JournalItems.hasCompass(stack) && journal.isEmpty()) {
                journal = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return compass ? journal : ItemStack.EMPTY;
    }

//#if MC < 26.1
    public JournalCompassRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }
//#endif
}
