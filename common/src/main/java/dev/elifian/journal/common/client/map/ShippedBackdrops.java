package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.datagen.CodecFilesProvider;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class ShippedBackdrops {

    private ShippedBackdrops() {
    }

    public static DataProvider provider(PackOutput output) {
        return new CodecFilesProvider<>(output, PackOutput.Target.RESOURCE_PACK, "wanderers_journal/backdrops", BackdropSets.Definition.CODEC, ShippedBackdrops::declare);
    }

    private static void declare(BiConsumer<ResourceLocation, BackdropSets.Definition> sets) {
        backdrop(sets, "default", List.of(), "default/specks", "overworld/haze_1", "overworld/haze_2");
        backdrop(sets, "overworld", List.of(Level.OVERWORLD.location()), "overworld/waves_1", "overworld/waves_2", "overworld/haze_1", "overworld/haze_2");
        backdrop(sets, "nether", List.of(Level.NETHER.location()), "nether/clouds_1", "nether/clouds_2", "nether/embers");
        backdrop(sets, "end", List.of(Level.END.location()), "end/stars_1", "end/stars_2", "end/void");
        backdrop(sets, "abyss", List.of(ResourceLocation.fromNamespaceAndPath("create_abyss", "abyss")), "abyss/bubbles", "overworld/haze_2");
        backdrop(sets, "astral", List.of(ResourceLocation.fromNamespaceAndPath("astral_dimension", "astral_dimension"), ResourceLocation.fromNamespaceAndPath("astral_dimension", "setback")), "astral/constellation_1", "astral/constellation_2", "astral/constellation_3");
    }

    private static void backdrop(BiConsumer<ResourceLocation, BackdropSets.Definition> sets, String name, List<ResourceLocation> dimensions, String... textures) {
        sets.accept(WanderersJournal.id(name), new BackdropSets.Definition(dimensions, Arrays.stream(textures).map(texture -> WanderersJournal.id("textures/gui/journal/backdrop/" + texture + ".png")).toList()));
    }
}
