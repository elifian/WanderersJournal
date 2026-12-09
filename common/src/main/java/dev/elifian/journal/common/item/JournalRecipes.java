package dev.elifian.journal.common.item;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
//#if MC >= 26.3
//$$ import net.minecraft.advancements.Advancement;
//$$ import net.minecraft.data.worldgen.BootstrapContext;
//#else
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
//#endif
//#if MC >= 26.1
//$$ import java.util.List;
//$$ import net.minecraft.resources.ResourceKey;
//$$ import net.minecraft.world.item.ItemStackTemplate;
//$$ import net.minecraft.world.item.crafting.CraftingRecipe;
//$$ import net.minecraft.world.item.crafting.Recipe;
//#else
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
//#endif

//#if MC >= 26.3
//$$ /** The recipes have no unlock advancements, so they skip the recipe builders that require one. */
//$$ public final class JournalRecipes extends RecipeProvider {
//$$
    //$$ private static final TagKey<Item> DYES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "dyes"));
//$$
    //$$ public JournalRecipes(BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        //$$ super(recipes, advancements);
    //$$ }
//$$
    //$$ @Override
    //$$ public void buildRecipes() {
        //$$ shapeless(JournalItems.journal(), Ingredient.of(Items.BOOK), Ingredient.of(Items.MAP));
        //$$ Ingredient dye = tag(DYES);
        //$$ shapeless(JournalItems.multiDyeItem(), dye, dye, dye, dye, dye, dye, dye, dye, Ingredient.of(Items.GLASS_BOTTLE));
        //$$ SpecialRecipeBuilder.special(() -> JournalCompassRecipe.INSTANCE).save(output, key("journal_with_compass"));
        //$$ SpecialRecipeBuilder.special(() -> MapCopyRecipe.INSTANCE).save(output, key("map_copy"));
    //$$ }
//$$
    //$$ private void shapeless(Item result, Ingredient... ingredients) {
        //$$ ShapelessRecipe recipe = new ShapelessRecipe(new Recipe.CommonInfo(true), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), new ItemStackTemplate(result), List.of(ingredients));
        //$$ output.accept(ResourceKey.create(Registries.RECIPE, BuiltInRegistries.ITEM.getKey(result)), recipe, null);
    //$$ }
//$$
    //$$ private static ResourceKey<Recipe<?>> key(String name) {
        //$$ return ResourceKey.create(Registries.RECIPE, WanderersJournal.id(name));
    //$$ }
//$$ }
//#elseif MC >= 26.1
//$$ /** The recipes have no unlock advancements, so they skip the recipe builders that require one. */
//$$ public final class JournalRecipes extends RecipeProvider {
//$$
    //$$ private static final TagKey<Item> DYES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "dyes"));
//$$
    //$$ private JournalRecipes(HolderLookup.Provider registries, RecipeOutput output) {
        //$$ super(registries, output);
    //$$ }
//$$
    //$$ @Override
    //$$ public void buildRecipes() {
        //$$ shapeless(JournalItems.journal(), Ingredient.of(Items.BOOK), Ingredient.of(Items.MAP));
        //$$ Ingredient dye = tag(DYES);
        //$$ shapeless(JournalItems.multiDyeItem(), dye, dye, dye, dye, dye, dye, dye, dye, Ingredient.of(Items.GLASS_BOTTLE));
        //$$ SpecialRecipeBuilder.special(() -> JournalCompassRecipe.INSTANCE).save(output, key("journal_with_compass"));
        //$$ SpecialRecipeBuilder.special(() -> MapCopyRecipe.INSTANCE).save(output, key("map_copy"));
    //$$ }
//$$
    //$$ private void shapeless(Item result, Ingredient... ingredients) {
        //$$ ShapelessRecipe recipe = new ShapelessRecipe(new Recipe.CommonInfo(true), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), new ItemStackTemplate(result), List.of(ingredients));
        //$$ output.accept(ResourceKey.create(Registries.RECIPE, BuiltInRegistries.ITEM.getKey(result)), recipe, null);
    //$$ }
//$$
    //$$ private static ResourceKey<Recipe<?>> key(String name) {
        //$$ return ResourceKey.create(Registries.RECIPE, WanderersJournal.id(name));
    //$$ }
//$$
    //$$ public static final class Runner extends RecipeProvider.Runner {
//$$
        //$$ public Runner(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
            //$$ super(output, registries);
        //$$ }
//$$
        //$$ @Override
        //$$ protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
            //$$ return new JournalRecipes(registries, output);
        //$$ }
//$$
        //$$ @Override
        //$$ public String getName() {
            //$$ return "Wanderer's Journal recipes";
        //$$ }
    //$$ }
//$$ }
//#else
/** The recipes have no unlock advancements, so they skip the recipe builders that require one. */
public final class JournalRecipes extends RecipeProvider {

    private static final TagKey<Item> DYES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "dyes"));

    public JournalRecipes(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public void buildRecipes(RecipeOutput output) {
        shapeless(output, JournalItems.journal(), Ingredient.of(Items.BOOK), Ingredient.of(Items.MAP));
        Ingredient dye = Ingredient.of(DYES);
        shapeless(output, JournalItems.multiDyeItem(), dye, dye, dye, dye, dye, dye, dye, dye, Ingredient.of(Items.GLASS_BOTTLE));
        SpecialRecipeBuilder.special(JournalCompassRecipe::new).save(output, WanderersJournal.id("journal_with_compass"));
        SpecialRecipeBuilder.special(MapCopyRecipe::new).save(output, WanderersJournal.id("map_copy"));
    }

    private static void shapeless(RecipeOutput output, Item result, Ingredient... ingredients) {
        output.accept(BuiltInRegistries.ITEM.getKey(result), new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(result), NonNullList.of(Ingredient.EMPTY, ingredients)), null);
    }
}
//#endif
