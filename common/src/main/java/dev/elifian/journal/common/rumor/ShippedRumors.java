package dev.elifian.journal.common.rumor;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.RumorTrigger;
import dev.elifian.journal.common.data.DataFiles;
import dev.elifian.journal.common.datagen.CodecFilesProvider;
import dev.elifian.journal.common.marker.Visibility;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
//#if MC >= 26.2
//$$ import net.minecraft.world.entity.EntityTypes;
//#endif

/** Rumors of the built-in vanilla rumors pack. */
public final class ShippedRumors {

    private ShippedRumors() {
    }

    public static DataProvider provider(PackOutput output) {
        PackOutput pack = new PackOutput(output.getOutputFolder().resolve(RumorFiles.VANILLA_PACK_PATH));
        return new CodecFilesProvider<>(pack, PackOutput.Target.DATA_PACK, "wanderers_journal/rumors", RumorEntry.CODEC, (entry, json) -> DataFiles.removeId(json), ShippedRumors::declare);
    }

    private static void declare(BiConsumer<ResourceLocation, RumorEntry> rumors) {
        rumor(rumors, "ancient_city", Level.OVERWORLD, structure(BuiltinStructures.ANCIENT_CITY), 256, 256, 10240, advancement("adventure/kill_mob_near_sculk_catalyst"), new RumorTriggers.OnItemUse(element(BuiltInRegistries.ITEM.getKey(Items.ECHO_SHARD)), false, 0.5f));
        rumor(rumors, "fortress", Level.NETHER, structure(BuiltinStructures.FORTRESS), 128, 64, 2048, advancement("story/enter_the_nether"));
        rumor(rumors, "mansion", Level.OVERWORLD, structure(BuiltinStructures.WOODLAND_MANSION), 384, 1024, 10240, cartographer(0.1f));
        rumor(rumors, "monument", Level.OVERWORLD, structure(BuiltinStructures.OCEAN_MONUMENT), 256, 512, 6144, cartographer(0.2f));
        rumor(rumors, "mushroom_fields", Level.OVERWORLD, biome(Biomes.MUSHROOM_FIELDS), 384, 512, 10240, wanderingTrader(0.1f));
        rumor(rumors, "outpost", Level.OVERWORLD, structure(BuiltinStructures.PILLAGER_OUTPOST), 192, 384, 4096, cartographer(0.2f), advancement("adventure/voluntary_exile"));
        rumor(rumors, "village", Level.OVERWORLD, new RumorTarget.OfStructure(new ExtraCodecs.TagOrElementLocation(StructureTags.VILLAGE.location(), true)), 160, 256, 3072, wanderingTrader(0.3f));
    }

    private static void rumor(BiConsumer<ResourceLocation, RumorEntry> rumors, String name, ResourceKey<Level> dimension, RumorTarget target, int radius, int minDistance, int maxDistance, RumorTrigger... triggers) {
        ResourceLocation id = WanderersJournal.id(name);
        String label = id.toLanguageKey("rumor");
        rumors.accept(id, new RumorEntry(id, target, dimension, radius, RumorEntry.MARKER, Optional.of(label), Optional.of(label + ".source"), Visibility.PRIVATE, minDistance, Optional.of(maxDistance), 1, Optional.of(20), List.of(triggers)));
    }

    private static RumorTarget structure(ResourceKey<Structure> key) {
        return new RumorTarget.OfStructure(element(key.location()));
    }

    private static RumorTarget biome(ResourceKey<Biome> key) {
        return new RumorTarget.OfBiome(element(key.location()));
    }

    private static ExtraCodecs.TagOrElementLocation element(ResourceLocation id) {
        return new ExtraCodecs.TagOrElementLocation(id, false);
    }

    private static RumorTrigger advancement(String path) {
        return new RumorTriggers.OnAdvancement(ResourceLocation.withDefaultNamespace(path), 1.0f);
    }

    private static RumorTrigger cartographer(float chance) {
//#if MC >= 26.1
        //$$ return new RumorTriggers.OnVillagerTrade(Optional.of(VillagerProfession.CARTOGRAPHER.identifier()), Optional.empty(), chance);
//#else
        return new RumorTriggers.OnVillagerTrade(Optional.of(BuiltInRegistries.VILLAGER_PROFESSION.getKey(VillagerProfession.CARTOGRAPHER)), Optional.empty(), chance);
//#endif
    }

    private static RumorTrigger wanderingTrader(float chance) {
        return new RumorTriggers.OnVillagerTrade(Optional.empty(), Optional.of(element(EntityType.getKey(EntityType.WANDERING_TRADER))), chance);
    }
}
