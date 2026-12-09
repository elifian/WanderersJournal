package dev.elifian.journal.common.datagen;

import dev.elifian.journal.common.bestiary.ShippedBestiary;
import dev.elifian.journal.common.client.catalog.ShippedHatches;
import dev.elifian.journal.common.client.map.ShippedBackdrops;
import dev.elifian.journal.common.client.map.ShippedTiles;
import dev.elifian.journal.common.client.marker.ShippedMarkerTypes;
import dev.elifian.journal.common.find.ShippedFinds;
import dev.elifian.journal.common.item.JournalItemModels;
import dev.elifian.journal.common.item.JournalItemTags;
import dev.elifian.journal.common.item.JournalRecipes;
import dev.elifian.journal.common.map.rules.ShippedMapRules;
import dev.elifian.journal.common.migration.ShippedAaTiles;
import dev.elifian.journal.common.rumor.ShippedRumors;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/** Every generated resource of the mod; the output is committed under {@code common/src/generated/<generated_resources>} of each version. */
public final class JournalDatagen {

    private JournalDatagen() {
    }

    public static void addProviders(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, Consumer<DataProvider> providers) {
//#if MC >= 26.1 && MC < 26.3
        //$$ providers.accept(new JournalRecipes.Runner(output, registries));
//#elseif MC < 26.1
        providers.accept(new JournalRecipes(output, registries));
//#endif
        providers.accept(new JournalItemModels(output));
        providers.accept(new JournalItemTags(output, registries));
        providers.accept(ShippedTiles.provider(output));
        providers.accept(ShippedBackdrops.provider(output));
        providers.accept(ShippedHatches.provider(output));
        providers.accept(ShippedMarkerTypes.provider(output));
        providers.accept(ShippedBestiary.provider(output));
        providers.accept(ShippedFinds.provider(output));
        ShippedMapRules.providers(output, providers);
        providers.accept(ShippedAaTiles.provider(output));
        providers.accept(ShippedRumors.provider(output));
    }
}
