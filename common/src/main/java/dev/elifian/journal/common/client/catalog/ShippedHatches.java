package dev.elifian.journal.common.client.catalog;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.bestiary.BestiaryCatalog;
import dev.elifian.journal.common.datagen.CodecFilesProvider;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class ShippedHatches {

    private ShippedHatches() {
    }

    public static DataProvider provider(PackOutput output) {
        return new CodecFilesProvider<>(output, PackOutput.Target.RESOURCE_PACK, "wanderers_journal/hatches", ChapterHatches.Definition.CODEC, ShippedHatches::declare);
    }

    private static void declare(BiConsumer<ResourceLocation, ChapterHatches.Definition> hatches) {
        dimensions(hatches, "default", List.of(), "overworld/arrows");
        dimensions(hatches, "overworld", List.of(Level.OVERWORLD.location()), "overworld/arrows");
        dimensions(hatches, "nether", List.of(Level.NETHER.location()), "nether/embers");
        dimensions(hatches, "end", List.of(Level.END.location()), "end/pearls");
        dimensions(hatches, "abyss", List.of(ResourceLocation.fromNamespaceAndPath("create_abyss", "abyss")), "abyss/bubbles");
        dimensions(hatches, "astral", List.of(ResourceLocation.fromNamespaceAndPath("astral_dimension", "astral_dimension"), ResourceLocation.fromNamespaceAndPath("astral_dimension", "setback")), "astral/stars");
        dimensions(hatches, "outer_lands", List.of(ResourceLocation.fromNamespaceAndPath("thaumaturge", "outer_lands")), "outer_lands/runes");
        dimensions(hatches, "sift", List.of(ResourceLocation.fromNamespaceAndPath("the_sift", "the_sift")), "sift/ichor");
        chapter(hatches, "creatures", BestiaryCatalog.OTHER_CHAPTER, "creatures/paws");
        chapter(hatches, "plants", WanderersJournal.id("plants"), "plants/flowers");
        chapter(hatches, "structures", WanderersJournal.id("structures"), "structures/bricks");
    }

    private static void dimensions(BiConsumer<ResourceLocation, ChapterHatches.Definition> hatches, String name, List<ResourceLocation> dimensions, String texture) {
        hatches.accept(WanderersJournal.id(name), new ChapterHatches.Definition(List.of(), dimensions, List.of(texture(texture)), ChapterHatches.Wash.DEFAULT));
    }

    private static void chapter(BiConsumer<ResourceLocation, ChapterHatches.Definition> hatches, String name, ResourceLocation chapter, String texture) {
        hatches.accept(WanderersJournal.id(name), new ChapterHatches.Definition(List.of(chapter), List.of(), List.of(texture(texture)), ChapterHatches.Wash.DEFAULT));
    }

    private static ResourceLocation texture(String path) {
        return WanderersJournal.id("textures/gui/journal/hatch/" + path + ".png");
    }
}
