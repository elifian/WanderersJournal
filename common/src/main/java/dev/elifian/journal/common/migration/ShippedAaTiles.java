package dev.elifian.journal.common.migration;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.datagen.CodecFilesProvider;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

public final class ShippedAaTiles {

    private static final List<String> ELEVATIONS = List.of("_high", "_low", "_mid", "_peak", "_valley");

    private ShippedAaTiles() {
    }

    public static DataProvider provider(PackOutput output) {
        return new CodecFilesProvider<>(output, PackOutput.Target.DATA_PACK, "wanderers_journal/migration", Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC), ShippedAaTiles::declare);
    }

    private static void declare(BiConsumer<ResourceLocation, Map<String, ResourceLocation>> files) {
        Map<String, ResourceLocation> table = new LinkedHashMap<>();
        aliasAntiqueAtlas(table);
        aliasAstralAndConsort(table);
        aliasHybridAquatic(table);
        aliasMinecraft(table);
        aliasModdedDimensions(table);
        files.accept(WanderersJournal.id("aa_tiles"), table);
    }

    private static void aliasAntiqueAtlas(Map<String, ResourceLocation> table) {
        elevations(table, "end_island", "antiqueatlas:end_island");
        elevations(table, "end_island_plants", "antiqueatlas:end_island_plants");
        elevations(table, "end_void", "antiqueatlas:end_void", "the_beyond:true_void");
        elevations(table, "lava", "antiqueatlas:lava");
        elevations(table, "lava_shore", "antiqueatlas:lava_shore");
        elevations(table, "nether_bridge", "antiqueatlas:nether_bridge");
        elevations(table, "nether_bridge_end_x", "antiqueatlas:nether_bridge_end_x");
        elevations(table, "nether_bridge_end_z", "antiqueatlas:nether_bridge_end_z");
        elevations(table, "nether_bridge_gate", "antiqueatlas:nether_bridge_gate");
        elevations(table, "nether_bridge_x", "antiqueatlas:nether_bridge_x");
        elevations(table, "nether_bridge_z", "antiqueatlas:nether_bridge_z");
        elevations(table, "nether_fort_stairs", "antiqueatlas:nether_fort_stairs");
        elevations(table, "nether_hall", "antiqueatlas:nether_hall");
        elevations(table, "nether_throne", "antiqueatlas:nether_throne");
        elevations(table, "nether_tower", "antiqueatlas:nether_tower");
        elevations(table, "nether_wall", "antiqueatlas:nether_wall");
        elevations(table, "butchers_shop", "antiqueatlas:npc_village_butchers_shop");
        elevations(table, "church", "antiqueatlas:npc_village_church");
        elevations(table, "farmland_large", "antiqueatlas:npc_village_farmland_large");
        elevations(table, "farmland_small", "antiqueatlas:npc_village_farmland_small");
        elevations(table, "hut", "antiqueatlas:npc_village_hut");
        elevations(table, "l_house", "antiqueatlas:npc_village_l_house");
        elevations(table, "library", "antiqueatlas:npc_village_library");
        elevations(table, "village_path_x", "antiqueatlas:npc_village_path_x");
        elevations(table, "village_path_z", "antiqueatlas:npc_village_path_z");
        elevations(table, "house_small", "antiqueatlas:npc_village_small_house");
        elevations(table, "smithy", "antiqueatlas:npc_village_smithy");
        elevations(table, "village_torch", "antiqueatlas:npc_village_torch");
        elevations(table, "well", "antiqueatlas:npc_village_well");
        elevations(table, "ravine", "antiqueatlas:ravine");
        elevations(table, "swamp_water", "antiqueatlas:swamp_water");
    }

    private static void aliasAstralAndConsort(Map<String, ResourceLocation> table) {
        elevations(table, "astral_amethyst_meadow", "astral_dimension:amethyst_meadow");
        elevations(table, "astral_astral_badlands", "astral_dimension:astral_badlands");
        elevations(table, "astral_coral_spines", "astral_dimension:coral_spines");
        elevations(table, "astral_dark_hive", "astral_dimension:dark_hive");
        elevations(table, "astral_dead_coral_reef", "astral_dimension:dead_coral_reef");
        elevations(table, "astral_electric_swamp", "astral_dimension:electric_swamp");
        elevations(table, "astral_faded_electric_swamp", "astral_dimension:faded_electric_swamp");
        elevations(table, "astral_fiery_birch_forest", "astral_dimension:fiery_birch_forest");
        elevations(table, "astral_fiery_forest", "astral_dimension:fiery_forest");
        elevations(table, "astral_frozen_harsh_barrens", "astral_dimension:frozen_harsh_barrens");
        elevations(table, "astral_frozen_postrum_reef", "astral_dimension:frozen_postrum_reef");
        elevations(table, "astral_lunar_canyon", "astral_dimension:lunar_canyon");
        elevations(table, "astral_pyrite_lunar_fields", "astral_dimension:pyrite_lunar_fields");
        elevations(table, "astral_sick_woods", "astral_dimension:sick_woods");
        elevations(table, "astral_sludgy_wasteland", "astral_dimension:sludgy_wasteland");
        elevations(table, "astral_soul_fiery_forest", "astral_dimension:soul_fiery_forest");
        elevations(table, "astral_synapse", "astral_dimension:synapse");
        elevations(table, "astral_void_postrum_reef", "astral_dimension:void_postrum_reef");
        elevations(table, "malum_blight", "consort:malum_blight");
        elevations(table, "thaumaturge_taint", "consort:thaumaturge_taint");
        elevations(table, "astral_abyss", "create_abyss:abyss");
        elevations(table, "nether_hive", "fightsfrights:bug_den");
    }

    private static void aliasHybridAquatic(Map<String, ResourceLocation> table) {
        elevations(table, "trench", "hybrid_aquatic:cold_trench", "hybrid_aquatic:frozen_trench", "hybrid_aquatic:lukewarm_trench", "hybrid_aquatic:trench", "hybrid_aquatic:warm_trench");
        elevations(table, "coral_reef", "hybrid_aquatic:coral_reef");
        elevations(table, "deep_coral_reef", "hybrid_aquatic:deep_coral_reef", "hybrid_aquatic:tropical_deep_coral_reef");
        elevations(table, "ow_deep_warm_ocean", "hybrid_aquatic:deep_warm_ocean");
        elevations(table, "red_meadow", "hybrid_aquatic:red_meadow");
        elevations(table, "seagrass_bed", "hybrid_aquatic:seagrass_bed");
        elevations(table, "tide_pools", "hybrid_aquatic:tide_pools");
        elevations(table, "ow_tropical_river", "hybrid_aquatic:tropical_river");
    }

    private static void aliasMinecraft(Map<String, ResourceLocation> table) {
        elevations(table, "bamboo_jungle", "minecraft:bamboo_jungle");
        elevations(table, "cherry_grove", "minecraft:cherry_grove");
        elevations(table, "cold_ocean", "minecraft:cold_ocean");
        elevations(table, "nether_crimson_forest", "minecraft:crimson_forest");
        elevations(table, "dark_forest", "minecraft:dark_forest");
        elevations(table, "deep_ocean", "minecraft:deep_cold_ocean", "minecraft:deep_lukewarm_ocean", "minecraft:deep_ocean");
        elevations(table, "deep_frozen_ocean", "minecraft:deep_frozen_ocean");
        elevations(table, "bryce", "minecraft:eroded_badlands");
        alias(table, "ow_flower_forest", "minecraft:flower_forest", "minecraft:flower_forest_low", "minecraft:flower_forest_valley");
        alias(table, "ow_flower_forest_hills", "minecraft:flower_forest_high", "minecraft:flower_forest_mid");
        alias(table, "mountains", "minecraft:flower_forest_peak");
        alias(table, "ow_grove", "minecraft:grove", "minecraft:grove_low", "minecraft:grove_valley");
        alias(table, "ow_grove_slope", "minecraft:grove_high", "minecraft:grove_mid", "minecraft:grove_peak");
        elevations(table, "ow_lukewarm_ocean", "minecraft:lukewarm_ocean");
        elevations(table, "mangrove", "minecraft:mangrove_swamp");
        elevations(table, "nether_wastes", "minecraft:nether_wastes");
        alias(table, "tall_birch", "minecraft:old_growth_birch_forest", "minecraft:old_growth_birch_forest_low", "minecraft:old_growth_birch_forest_valley");
        alias(table, "tall_birch_hills", "minecraft:old_growth_birch_forest_high", "minecraft:old_growth_birch_forest_mid");
        alias(table, "mega_taiga", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_pine_taiga_low", "minecraft:old_growth_pine_taiga_valley");
        alias(table, "mega_taiga_hills", "minecraft:old_growth_pine_taiga_high", "minecraft:old_growth_pine_taiga_mid");
        alias(table, "mega_spruce", "minecraft:old_growth_spruce_taiga", "minecraft:old_growth_spruce_taiga_low", "minecraft:old_growth_spruce_taiga_valley");
        alias(table, "mega_spruce_hills", "minecraft:old_growth_spruce_taiga_high", "minecraft:old_growth_spruce_taiga_mid");
        elevations(table, "ow_river", "minecraft:river");
        elevations(table, "snowy_beach", "minecraft:snowy_beach");
        elevations(table, "nether_soul_sand_valley", "minecraft:soul_sand_valley");
        alias(table, "jungle_edge", "minecraft:sparse_jungle", "minecraft:sparse_jungle_low", "minecraft:sparse_jungle_valley");
        alias(table, "jungle_edge_hills", "minecraft:sparse_jungle_high", "minecraft:sparse_jungle_mid");
        elevations(table, "ow_warm_ocean", "minecraft:warm_ocean");
        elevations(table, "nether_warped_forest", "minecraft:warped_forest");
        elevations(table, "ow_windswept_forest", "minecraft:windswept_forest");
        elevations(table, "gravelly_hills", "minecraft:windswept_gravelly_hills");
        elevations(table, "ow_windswept_savanna", "minecraft:windswept_savanna");
        elevations(table, "plateau_mesa_trees", "minecraft:wooded_badlands");
    }

    private static void aliasModdedDimensions(Map<String, ResourceLocation> table) {
        elevations(table, "nether_black_ice_glaciers", "netherexp:black_ice_glaciers");
        elevations(table, "eerie", "thaumaturge:eerie");
        elevations(table, "beyond_eldritch", "thaumaturge:eldritch");
        elevations(table, "magical_forest", "thaumaturge:magical_forest");
        elevations(table, "tainted_lands", "thaumaturge:tainted_lands");
        elevations(table, "beyond_attracta_expanse", "the_beyond:attracta_expanse");
        elevations(table, "beyond_chestral_hollows", "the_beyond:chestral_hollows");
        elevations(table, "beyond_fumarole_uplands", "the_beyond:fumarole_uplands");
        elevations(table, "beyond_lustrous_echoes", "the_beyond:lustrous_echoes");
        elevations(table, "beyond_peer_lands", "the_beyond:peer_lands");
        elevations(table, "beyond_the_paths", "the_beyond:the_paths");
        elevations(table, "sift_coral_forest", "the_sift:coral_forest");
        elevations(table, "sift_coral_meadow", "the_sift:coral_meadow");
        elevations(table, "sift_corrupted", "the_sift:corrupted_sift");
        elevations(table, "mountains_snow_caps", "the_sift:ichor_snowy_peaks");
        elevations(table, "sift_organic_desert", "the_sift:organic_desert");
        elevations(table, "sift_overgrown_clearing", "the_sift:overgrown_clearing");
        elevations(table, "sift_overgrown_forest", "the_sift:overgrown_forest");
        elevations(table, "sift_wastes", "the_sift:sift_wastes");
    }

    private static void elevations(Map<String, ResourceLocation> table, String tile, String... atlasTiles) {
        for (String atlasTile : atlasTiles) {
            alias(table, tile, atlasTile);
            for (String elevation : ELEVATIONS) alias(table, tile, atlasTile + elevation);
        }
    }

    private static void alias(Map<String, ResourceLocation> table, String tile, String... atlasTiles) {
        for (String atlasTile : atlasTiles) table.put(atlasTile, WanderersJournal.id(tile));
    }
}
