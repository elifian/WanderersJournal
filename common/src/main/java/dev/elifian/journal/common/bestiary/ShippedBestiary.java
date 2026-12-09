package dev.elifian.journal.common.bestiary;

import dev.elifian.journal.common.datagen.CodecFilesProvider;
import dev.elifian.journal.common.map.rules.BiomeMatcher;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
//#if MC >= 26.2
//$$ import net.minecraft.world.entity.EntityTypes;
//#endif

/** Habitats of creatures whose spawns the bestiary cannot derive from biome spawn lists. */
public final class ShippedBestiary {

    private ShippedBestiary() {
    }

    public static DataProvider provider(PackOutput output) {
        return new CodecFilesProvider<>(output, PackOutput.Target.DATA_PACK, "wanderers_journal/bestiary", BestiaryOverride.CODEC, ShippedBestiary::declare);
    }

    private static void declare(BiConsumer<ResourceLocation, BestiaryOverride> overrides) {
        inBiomes(overrides, EntityType.ALLAY, tag(BiomeTags.HAS_PILLAGER_OUTPOST), tag(BiomeTags.HAS_WOODLAND_MANSION));
        inDimensions(overrides, EntityType.BEE, Level.OVERWORLD);
        inBiomes(overrides, EntityType.BREEZE, tag(BiomeTags.HAS_TRIAL_CHAMBERS));
        inDimensions(overrides, EntityType.CAMEL, Level.OVERWORLD);
        inBiomes(overrides, EntityType.CAVE_SPIDER, tag(BiomeTags.HAS_MINESHAFT));
        inBiomes(overrides, EntityType.ELDER_GUARDIAN, tag(BiomeTags.HAS_OCEAN_MONUMENT));
        inDimensions(overrides, EntityType.ENDER_DRAGON, Level.END);
        inDimensions(overrides, EntityType.ENDERMITE, Level.OVERWORLD, Level.END);
        inBiomes(overrides, EntityType.EVOKER, tag(BiomeTags.HAS_WOODLAND_MANSION));
        inDimensions(overrides, EntityType.IRON_GOLEM, Level.OVERWORLD);
        inDimensions(overrides, EntityType.MULE, Level.OVERWORLD);
        inDimensions(overrides, EntityType.PHANTOM, Level.OVERWORLD);
        inBiomes(overrides, EntityType.PIGLIN_BRUTE, tag(BiomeTags.HAS_BASTION_REMNANT));
        inDimensions(overrides, EntityType.RAVAGER, Level.OVERWORLD);
        inBiomes(overrides, EntityType.SHULKER, tag(BiomeTags.HAS_END_CITY));
        inBiomes(overrides, EntityType.SILVERFISH, tag(BiomeTags.HAS_STRONGHOLD));
        inDimensions(overrides, EntityType.SKELETON_HORSE, Level.OVERWORLD);
        inDimensions(overrides, EntityType.SNIFFER, Level.OVERWORLD);
        inDimensions(overrides, EntityType.SNOW_GOLEM, Level.OVERWORLD);
        inDimensions(overrides, EntityType.TADPOLE, Level.OVERWORLD);
        inDimensions(overrides, EntityType.TRADER_LLAMA, Level.OVERWORLD);
        inBiomes(overrides, EntityType.VEX, tag(BiomeTags.HAS_WOODLAND_MANSION));
        inDimensions(overrides, EntityType.VILLAGER, Level.OVERWORLD);
        inBiomes(overrides, EntityType.VINDICATOR, tag(BiomeTags.HAS_WOODLAND_MANSION), tag(BiomeTags.HAS_PILLAGER_OUTPOST));
        inDimensions(overrides, EntityType.WANDERING_TRADER, Level.OVERWORLD);
        inBiomes(overrides, EntityType.WARDEN, biome(Biomes.DEEP_DARK));
        inDimensions(overrides, EntityType.WITHER, Level.OVERWORLD);
        inDimensions(overrides, EntityType.ZOGLIN, Level.OVERWORLD);
        inDimensions(overrides, EntityType.ZOMBIE_HORSE, Level.OVERWORLD);
    }

    private static void inBiomes(BiConsumer<ResourceLocation, BestiaryOverride> overrides, EntityType<?> type, BiomeMatcher... biomes) {
        habitat(overrides, type, new BestiaryOverride.Habitat(Optional.of(List.of(biomes)), Optional.empty()));
    }

    @SafeVarargs
    private static void inDimensions(BiConsumer<ResourceLocation, BestiaryOverride> overrides, EntityType<?> type, ResourceKey<Level>... dimensions) {
        habitat(overrides, type, new BestiaryOverride.Habitat(Optional.empty(), Optional.of(Arrays.stream(dimensions).map(ResourceKey::location).toList())));
    }

    private static void habitat(BiConsumer<ResourceLocation, BestiaryOverride> overrides, EntityType<?> type, BestiaryOverride.Habitat habitat) {
        overrides.accept(EntityType.getKey(type), new BestiaryOverride(Optional.empty(), false, false, Optional.empty(), Optional.of(habitat), Optional.empty(), Optional.empty(), Optional.empty()));
    }

    private static BiomeMatcher tag(TagKey<Biome> tag) {
        return new BiomeMatcher(tag.location(), true);
    }

    private static BiomeMatcher biome(ResourceKey<Biome> biome) {
        return new BiomeMatcher(biome.location(), false);
    }
}
