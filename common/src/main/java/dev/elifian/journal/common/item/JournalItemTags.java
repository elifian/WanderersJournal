package dev.elifian.journal.common.item;

import dev.elifian.journal.common.item.ink.JournalInk;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
//#if MC >= 26.2
//$$ import net.minecraft.data.tags.TagsProvider;
//#elseif MC >= 26.1
//$$ import net.minecraft.data.tags.KeyTagProvider;
//#else
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
//#endif
//#if MC >= 26.1
//$$ import net.minecraft.tags.TagKey;
//#endif

//#if MC >= 26.2
//$$ public final class JournalItemTags extends TagsProvider<Item> {
//#elseif MC >= 26.1
//$$ public final class JournalItemTags extends KeyTagProvider<Item> {
//#else
public final class JournalItemTags extends IntrinsicHolderTagsProvider<Item> {
//#endif

    public JournalItemTags(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
//#if MC >= 26.1
        //$$ super(output, Registries.ITEM, registries);
//#else
        super(output, Registries.ITEM, registries, item -> item.builtInRegistryHolder().key());
//#endif
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        for (DyeColor dye : DyeColor.values()) {
//#if MC >= 26.1
            //$$ tag(JournalInk.sources(dye)).addOptionalTag(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "dyes/" + dye.getName())));
//#else
            tag(JournalInk.sources(dye)).addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "dyes/" + dye.getName()));
//#endif
        }
//#if MC >= 26.1
        //$$ tag(JournalInk.PRISMATIC_SOURCES).add(JournalItems.multiDyeItem().builtInRegistryHolder().key());
//#else
        tag(JournalInk.PRISMATIC_SOURCES).add(JournalItems.multiDyeItem());
//#endif
//#if MC >= 26.1
        //$$ tag(JournalItems.COMPASSES).add(Items.COMPASS.builtInRegistryHolder().key());
//#else
        tag(JournalItems.COMPASSES).add(Items.COMPASS);
//#endif
    }
}
