package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.TileRef;
import dev.elifian.journal.common.api.TileTextureSpec;
import dev.elifian.journal.common.datagen.CodecFilesProvider;
import java.util.Arrays;
import java.util.function.BiConsumer;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

public final class ShippedTiles {

    /** Every water tile: they join and dither into each other, so a coast shows only where water meets land. */
    private static final String WATER = "water";
    private static final String COAST = "coast";
    private static final String NETHER_LAND = "nether_land";
    private static final String SIFT = "sift";

    private ShippedTiles() {
    }

    public static DataProvider provider(PackOutput output) {
        return new CodecFilesProvider<>(output, PackOutput.Target.RESOURCE_PACK, "wanderers_journal/tiles", TileTextures.DEFINITION, ShippedTiles::declare);
    }

    private static void declare(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        declareAstral(sets);
        declareBeyond(sets);
        declareModded(sets);
        declareStructures(sets);
        declareWater(sets);
        declareNetherAndEnd(sets);
        declareWoodland(sets);
        declareHighlands(sets);
        declareOpenLand(sets);
        declareSift(sets);
    }

    private static void declareAstral(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "astral_abyss", Tile.numbered("astral/abyss/astral_abyss", 4));
        tile(sets, "astral_amethyst_meadow", Tile.numbered("astral/amethyst_meadow/astral_amethyst_meadow", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_coral_spines", "astral_faded_electric_swamp", "astral_fiery_birch_forest", "astral_frozen_harsh_barrens", "astral_pyrite_lunar_fields", "astral_astral_badlands", "astral_dead_coral_reef", "astral_fiery_forest", "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_astral_badlands", Tile.numbered("astral/astral_badlands/astral_astral_badlands", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_dead_coral_reef", "astral_fiery_forest", "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_coral_spines", Tile.numbered("astral/coral_spines/astral_coral_spines", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_faded_electric_swamp", "astral_fiery_birch_forest", "astral_frozen_harsh_barrens", "astral_pyrite_lunar_fields", "astral_astral_badlands", "astral_dead_coral_reef", "astral_fiery_forest", "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_dark_hive", Tile.numbered("astral/dark_hive/astral_dark_hive", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_dead_coral_reef", Tile.numbered("astral/dead_coral_reef/astral_dead_coral_reef", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_fiery_forest", "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_electric_swamp", Tile.numbered("astral/electric_swamp/astral_electric_swamp", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_faded_electric_swamp", Tile.numbered("astral/faded_electric_swamp/astral_faded_electric_swamp", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_fiery_birch_forest", "astral_frozen_harsh_barrens", "astral_pyrite_lunar_fields", "astral_astral_badlands", "astral_dead_coral_reef", "astral_fiery_forest", "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_fiery_birch_forest", Tile.numbered("astral/fiery_birch_forest/astral_fiery_birch_forest", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_frozen_harsh_barrens", "astral_pyrite_lunar_fields", "astral_astral_badlands", "astral_dead_coral_reef", "astral_fiery_forest", "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_fiery_forest", Tile.numbered("astral/fiery_forest/astral_fiery_forest", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_frozen_harsh_barrens", Tile.numbered("astral/frozen_harsh_barrens/astral_frozen_harsh_barrens", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_pyrite_lunar_fields", "astral_astral_badlands", "astral_dead_coral_reef", "astral_fiery_forest", "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_frozen_postrum_reef", Tile.numbered("astral/frozen_postrum_reef/astral_frozen_postrum_reef", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_lunar_canyon", Tile.numbered("astral/lunar_canyon/astral_lunar_canyon", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_pyrite_lunar_fields", Tile.numbered("astral/pyrite_lunar_fields/astral_pyrite_lunar_fields", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_astral_badlands", "astral_dead_coral_reef", "astral_fiery_forest", "astral_frozen_postrum_reef", "astral_lunar_canyon", "astral_synapse", "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_sick_woods", Tile.numbered("astral/sick_woods/astral_sick_woods", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_sludgy_wasteland", Tile.numbered("astral/sludgy_wasteland/astral_sludgy_wasteland", 4));
        tile(sets, "astral_soul_fiery_forest", Tile.numbered("astral/soul_fiery_forest/astral_soul_fiery_forest", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_synapse", Tile.numbered("astral/synapse/astral_synapse", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_electric_swamp", "astral_soul_fiery_forest", "astral_sick_woods", "astral_dark_hive", "astral_void_postrum_reef", "astral_sludgy_wasteland"));
        tile(sets, "astral_void_postrum_reef", Tile.numbered("astral/void_postrum_reef/astral_void_postrum_reef", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_sludgy_wasteland"));
    }

    private static void declareBeyond(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "beyond_attracta_expanse", Tile.numbered("beyond/attracta_expanse/beyond_attracta_expanse", 4).stitch(TileTextureSpec.Stitch.BOTH, "beyond_lustrous_echoes", "beyond_chestral_hollows", "beyond_peer_lands", "beyond_the_paths", "beyond_fumarole_uplands", "beyond_eldritch", "astral_abyss"));
        tile(sets, "beyond_chestral_hollows", Tile.numbered("beyond/chestral_hollows/beyond_chestral_hollows", 4).stitch(TileTextureSpec.Stitch.BOTH, "beyond_peer_lands", "beyond_the_paths", "beyond_fumarole_uplands", "beyond_eldritch", "astral_abyss"));
        tile(sets, "beyond_eldritch", Tile.numbered("beyond/eldritch/beyond_eldritch", 4).stitch(TileTextureSpec.Stitch.BOTH, "astral_abyss"));
        tile(sets, "beyond_fumarole_uplands", Tile.numbered("beyond/fumarole_uplands/beyond_fumarole_uplands", 4).stitch(TileTextureSpec.Stitch.BOTH, "beyond_eldritch", "astral_abyss"));
        tile(sets, "beyond_lustrous_echoes", Tile.numbered("beyond/lustrous_echoes/beyond_lustrous_echoes", 4).stitch(TileTextureSpec.Stitch.BOTH, "beyond_chestral_hollows", "beyond_peer_lands", "beyond_the_paths", "beyond_fumarole_uplands", "beyond_eldritch", "astral_abyss"));
        tile(sets, "beyond_peer_lands", Tile.numbered("beyond/peer_lands/beyond_peer_lands", 4).stitch(TileTextureSpec.Stitch.BOTH, "beyond_the_paths", "beyond_fumarole_uplands", "beyond_eldritch", "astral_abyss"));
        tile(sets, "beyond_the_paths", Tile.numbered("beyond/the_paths/beyond_the_paths", 4).stitch(TileTextureSpec.Stitch.BOTH, "beyond_fumarole_uplands", "beyond_eldritch", "astral_abyss"));
    }

    private static void declareModded(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "eerie", Tile.numbered("modded/eerie/eerie", 2));
        tile(sets, "malum_blight", Tile.numbered("modded/malum_blight/malum_blight", 4));
        tile(sets, "tainted_lands", Tile.numbered("modded/tainted_lands/tainted_lands", 4));
        tile(sets, "thaumaturge_taint", Tile.numbered("modded/thaumaturge_taint/thaumaturge_taint", 4));
    }

    private static void declareStructures(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "butchers_shop", Tile.of("overworld/structures/butchers_shop"));
        tile(sets, "church", Tile.of("overworld/structures/church"));
        tile(sets, "farmland_large", Tile.of("overworld/structures/farmland_l"));
        tile(sets, "farmland_small", Tile.of("overworld/structures/farmland_s"));
        tile(sets, "fence", Tile.of("overworld/structures/fence").stitch(TileTextureSpec.Stitch.BOTH, "house"));
        tile(sets, "house", Tile.of("overworld/structures/house"));
        tile(sets, "house_small", Tile.of("overworld/structures/house_small"));
        tile(sets, "hut", Tile.of("overworld/structures/hut"));
        tile(sets, "l_house", Tile.of("overworld/structures/l_house"));
        tile(sets, "library", Tile.of("overworld/structures/library"));
        tile(sets, "nether_bridge", Tile.of("nether/structures/nether_bridge")
                .stitch(TileTextureSpec.Stitch.BOTH, "nether_bridge_gate", "nether_tower", "nether_hall", "nether_fort_stairs", "nether_throne")
                .stitch(TileTextureSpec.Stitch.VERTICAL, "nether_bridge_z", "nether_bridge_end_z")
                .stitch(TileTextureSpec.Stitch.HORIZONTAL, "nether_bridge_x", "nether_bridge_end_x"));
        tile(sets, "nether_bridge_end_x", Tile.of("nether/structures/nether_bridge_end_x").stitch(TileTextureSpec.Stitch.HORIZONTAL, "nether_bridge_gate", "nether_tower", "nether_hall", "nether_fort_stairs", "nether_throne", "nether_bridge", "nether_bridge_x"));
        tile(sets, "nether_bridge_end_z", Tile.of("nether/structures/nether_bridge_end_z").stitch(TileTextureSpec.Stitch.VERTICAL, "nether_bridge_gate", "nether_tower", "nether_hall", "nether_fort_stairs", "nether_throne", "nether_bridge", "nether_bridge_z"));
        tile(sets, "nether_bridge_gate", Tile.of("nether/structures/nether_bridge_gate")
                .stitch(TileTextureSpec.Stitch.BOTH, "nether_bridge", "nether_tower", "nether_hall", "nether_fort_stairs", "nether_throne")
                .stitch(TileTextureSpec.Stitch.VERTICAL, "nether_bridge_z", "nether_bridge_end_z")
                .stitch(TileTextureSpec.Stitch.HORIZONTAL, "nether_bridge_x", "nether_bridge_end_x"));
        tile(sets, "nether_bridge_x", Tile.of("nether/structures/nether_bridge_x").stitch(TileTextureSpec.Stitch.HORIZONTAL, "nether_bridge_gate", "nether_tower", "nether_hall", "nether_fort_stairs", "nether_throne", "nether_bridge", "nether_bridge_end_x"));
        tile(sets, "nether_bridge_z", Tile.of("nether/structures/nether_bridge_z").stitch(TileTextureSpec.Stitch.VERTICAL, "nether_bridge_gate", "nether_tower", "nether_hall", "nether_fort_stairs", "nether_throne", "nether_bridge", "nether_bridge_end_z"));
        tile(sets, "nether_fort_stairs", Tile.of("nether/structures/nether_fort_stairs")
                .stitch(TileTextureSpec.Stitch.BOTH, "nether_bridge_gate", "nether_bridge", "nether_hall", "nether_wall", "nether_tower", "nether_throne")
                .stitch(TileTextureSpec.Stitch.VERTICAL, "nether_bridge_z", "nether_bridge_end_z")
                .stitch(TileTextureSpec.Stitch.HORIZONTAL, "nether_bridge_x", "nether_bridge_end_x"));
        tile(sets, "nether_hall", Tile.of("nether/structures/nether_hall").stitch(TileTextureSpec.Stitch.BOTH, "nether_wall", "nether_fort_stairs"));
        tile(sets, "nether_throne", Tile.of("nether/structures/nether_throne")
                .stitch(TileTextureSpec.Stitch.BOTH, "nether_bridge_gate", "nether_bridge", "nether_hall", "nether_tower", "nether_fort_stairs")
                .stitch(TileTextureSpec.Stitch.VERTICAL, "nether_bridge_z", "nether_bridge_end_z")
                .stitch(TileTextureSpec.Stitch.HORIZONTAL, "nether_bridge_x", "nether_bridge_end_x"));
        tile(sets, "nether_tower", Tile.of("nether/structures/nether_tower")
                .stitch(TileTextureSpec.Stitch.BOTH, "nether_bridge_gate", "nether_bridge", "nether_hall", "nether_fort_stairs", "nether_throne")
                .stitch(TileTextureSpec.Stitch.VERTICAL, "nether_bridge_z", "nether_bridge_end_z")
                .stitch(TileTextureSpec.Stitch.HORIZONTAL, "nether_bridge_x", "nether_bridge_end_x"));
        tile(sets, "nether_wall", Tile.of("nether/structures/nether_wall").stitch(TileTextureSpec.Stitch.BOTH, "nether_hall", "nether_fort_stairs"));
        tile(sets, "smithy", Tile.of("overworld/structures/smithy"));
        tile(sets, "village_path_x", Tile.of("overworld/structures/village_path_x").stitch(TileTextureSpec.Stitch.BOTH, "village_path_z"));
        tile(sets, "village_path_z", Tile.of("overworld/structures/village_path_z").stitch(TileTextureSpec.Stitch.BOTH, "village_path_x"));
        tile(sets, "village_torch", Tile.of("overworld/structures/village_torch"));
        tile(sets, "well", Tile.of("overworld/structures/well"));
    }

    private static void declareWater(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "cold_ocean", Tile.of("overworld/water/cold_ocean").water());
        tile(sets, "coral_reef", Tile.of("overworld/water/coral_reef").water());
        tile(sets, "deep_coral_reef", Tile.of("overworld/water/deep_coral_reef").water());
        tile(sets, "deep_frozen_ocean", Tile.of("overworld/water/deep_frozen_ocean").water());
        tile(sets, "deep_ocean", Tile.of("overworld/water/deep_ocean").water());
        tile(sets, "ow_deep_warm_ocean", Tile.numbered("overworld/water/ow_deep_warm_ocean", 2).water());
        tile(sets, "ow_lukewarm_ocean", Tile.numbered("overworld/water/ow_lukewarm_ocean", 3).water());
        tile(sets, "ow_river", Tile.numbered("overworld/water/ow_river", 3).water());
        tile(sets, "ow_tropical_river", Tile.numbered("overworld/water/ow_tropical_river", 3).water());
        tile(sets, "ow_warm_ocean", Tile.numbered("overworld/water/ow_warm_ocean", 3).water());
        tile(sets, "rock_shore", Tile.of("overworld/water/rock_shore").coast());
        tile(sets, "seagrass_bed", Tile.of("overworld/water/seagrass_bed").water());
        tile(sets, "shore", Tile.numbered("overworld/water/shore", 3).coast());
        tile(sets, "tide_pools", Tile.of("overworld/water/tide_pools").coast());
        tile(sets, "trench", Tile.of("overworld/water/trench").water());
        tile(sets, "water", Tile.numbered("overworld/water/water", 2).water());
    }

    private static void declareNetherAndEnd(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "basalt_deltas", Tile.of("nether/basalt_columns/basalt_columns1", "nether/basalt_columns/basalt_columns2", "nether/basalt_columns/basalt_columns3", "nether/basalt_columns_lava/basalt_columns_lava1"));
        tile(sets, "end_island", Tile.numbered("end/island/end_island", 2).stitch(TileTextureSpec.Stitch.BOTH, "end_island_plants"));
        tile(sets, "end_island_plants", Tile.of("end/island/end_island", "end/island_plants/end_island_plants", "end/island_plants/end_island_plants2").stitch(TileTextureSpec.Stitch.BOTH, "end_island"));
        tile(sets, "end_void", Tile.of("end/void/end_void"));
        tile(sets, "lava", Tile.numbered("nether/lava/nether_lava", 3).stitch(TileTextureSpec.Stitch.BOTH, "lava_shore", "nether_bridge", "nether_bridge_gate", "nether_tower", "nether_throne", "nether_wall", "nether_hall", "nether_fort_stairs", "nether_bridge_x", "nether_bridge_end_x", "nether_bridge_z", "nether_bridge_end_z"));
        tile(sets, "lava_shore", Tile.numbered("nether/lava_shore/nether_lava_shore", 3).shore("lava"));
        tile(sets, "nether_black_ice_glaciers", Tile.numbered("nether/black_ice_glaciers/nether_black_ice_glaciers", 3).family(NETHER_LAND));
        tile(sets, "nether_crimson_forest", Tile.numbered("nether/crimson_forest/nether_crimson_forest", 4).family(NETHER_LAND));
        tile(sets, "nether_hive", Tile.numbered("nether/hive/nether_hive", 3).family(NETHER_LAND));
        tile(sets, "nether_soul_sand_valley", Tile.numbered("nether/soul_sand_valley/nether_soul_sand_valley", 4).family(NETHER_LAND));
        tile(sets, "nether_warped_forest", Tile.numbered("nether/warped_forest/nether_warped_forest", 4).family(NETHER_LAND));
        tile(sets, "nether_wastes", Tile.numbered("nether/wastes/nether_wastes", 4).family(NETHER_LAND));
    }

    private static void declareWoodland(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "bamboo_jungle", Tile.numbered("overworld/jungle/bamboo_jungle", 2));
        tile(sets, "birch", Tile.numbered("overworld/forest/birch", 2));
        tile(sets, "birch_hills", Tile.numbered("overworld/forest/birch_hills", 2));
        tile(sets, "cherry_grove", Tile.numbered("overworld/forest/cherry_grove", 2));
        tile(sets, "dark_forest", Tile.numbered("overworld/forest/dark_forest", 2));
        tile(sets, "dense_birch", Tile.of("overworld/forest/dense_birch"));
        tile(sets, "dense_forest", Tile.numbered("overworld/forest/dense_forest", 2));
        tile(sets, "dense_forest_hills", Tile.numbered("overworld/forest/dense_forest_hills", 2));
        tile(sets, "forest", Tile.numbered("overworld/forest/forest", 3));
        tile(sets, "forest_flowers", Tile.numbered("overworld/forest/forest_flowers", 3));
        tile(sets, "forest_hills", Tile.numbered("overworld/forest/forest_hills", 3));
        tile(sets, "jungle", Tile.numbered("overworld/jungle/jungle", 2));
        tile(sets, "jungle_cliffs", Tile.of("overworld/jungle/jungle_cliffs", "overworld/jungle/jungle_cliffs2", "overworld/mountains/bushes_cliffs"));
        tile(sets, "jungle_edge", Tile.of("overworld/jungle/jungle_edge", "overworld/jungle/jungle_edge2", "overworld/jungle/jungle_edge3", "overworld/plains/grass2", "overworld/plains/grass3", "overworld/plains/grass4"));
        tile(sets, "jungle_edge_hills", new Tile()
                .texture("overworld/jungle/jungle_edge_hills", 1)
                .texture("overworld/jungle/jungle_edge_hills2", 1)
                .texture("overworld/jungle/jungle_edge_hills3", 1)
                .texture("overworld/mountains/hills_grass", 2));
        tile(sets, "jungle_hills", Tile.numbered("overworld/jungle/jungle_hills", 2));
        tile(sets, "magical_forest", Tile.numbered("overworld/forest/magical_forest", 4));
        tile(sets, "mangrove", Tile.of("overworld/swamp/mangrove"));
        tile(sets, "ow_flower_forest", Tile.numbered("overworld/forest/ow_flower_forest", 3));
        tile(sets, "ow_flower_forest_hills", Tile.numbered("overworld/forest/ow_flower_forest_hills", 3));
        tile(sets, "ow_windswept_forest", Tile.numbered("overworld/forest/ow_windswept_forest", 3));
        tile(sets, "sparse_forest", Tile.of("overworld/forest/forest_sparse", "overworld/forest/forest_sparse2", "overworld/forest/forest_sparse3", "overworld/plains/grass", "overworld/plains/grass2", "overworld/plains/grass3", "overworld/plains/grass4"));
        tile(sets, "sparse_forest_hills", new Tile()
                .texture("overworld/forest/forest_sparse_hills", 1)
                .texture("overworld/forest/forest_sparse_hills2", 1)
                .texture("overworld/forest/forest_sparse_hills3", 1)
                .texture("overworld/mountains/hills", 2)
                .texture("overworld/mountains/hills_bushes", 1));
        tile(sets, "swamp", new Tile()
                .texture("overworld/swamp/swamp", 3)
                .texture("overworld/swamp/swamp2", 1)
                .texture("overworld/swamp/swamp3", 1)
                .texture("overworld/swamp/swamp4", 1)
                .texture("overworld/swamp/swamp5", 1)
                .texture("overworld/swamp/swamp6", 1)
                .stitch(TileTextureSpec.Stitch.BOTH, "swamp_hills", "swamp_water"));
        tile(sets, "swamp_hills", Tile.numbered("overworld/swamp/swamp_hills", 5));
        tile(sets, "swamp_water", new Tile()
                .texture("overworld/swamp/swamp", 3)
                .texture("overworld/swamp/swamp2", 1)
                .texture("overworld/swamp/swamp3", 1)
                .texture("overworld/swamp/swamp4", 1)
                .texture("overworld/swamp/swamp5", 1)
                .texture("overworld/swamp/swamp6", 1)
                .stitch(TileTextureSpec.Stitch.BOTH, "swamp_hills", "swamp"));
        tile(sets, "tall_birch", Tile.numbered("overworld/forest/tall_birch", 2));
        tile(sets, "tall_birch_hills", Tile.numbered("overworld/forest/tall_birch_hills", 2));
    }

    private static void declareHighlands(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "cave_walls", Tile.of("overworld/mountains/cave_walls"));
        tile(sets, "desert_hills", new Tile()
                .texture("overworld/mountains/hills", 5)
                .texture("overworld/desert/sand", 2)
                .texture("overworld/desert/sand2", 2)
                .texture("overworld/desert/sand3", 2)
                .texture("overworld/desert/sand_bushes", 2)
                .texture("overworld/desert/cacti", 1)
                .stitch(TileTextureSpec.Stitch.BOTH, "mesa", "bryce"));
        tile(sets, "gravelly_hills", Tile.of("overworld/mountains/gravelly_hills"));
        tile(sets, "hills", new Tile().texture("overworld/mountains/hills", 3).texture("overworld/mountains/hills_bushes", 1));
        tile(sets, "ice", Tile.of("overworld/snow/ice_noborder").stitch(TileTextureSpec.Stitch.BOTH, "snow", "snow_hills", "snow_pines", "snow_pines_hills", "ice_spikes"));
        tile(sets, "ice_spikes", Tile.numbered("overworld/snow/ice_spikes", 2).flowInto("ice"));
        tile(sets, "mega_spruce", Tile.numbered("overworld/taiga/mega_spruce", 2));
        tile(sets, "mega_spruce_hills", Tile.numbered("overworld/taiga/mega_spruce", 2));
        tile(sets, "mega_taiga", new Tile().texture("overworld/taiga/mega_taiga", 2).texture("overworld/taiga/mega_taiga2", 1));
        tile(sets, "mega_taiga_hills", new Tile().texture("overworld/taiga/mega_taiga_hills", 2).texture("overworld/taiga/mega_taiga_hills2", 1));
        tile(sets, "mountains", new Tile()
                .texture("overworld/mountains/mountains", 2)
                .texture("overworld/mountains/mountains2", 2)
                .texture("overworld/mountains/mountains3", 1)
                .texture("overworld/mountains/mountains4", 1)
                .texture("overworld/mountains/mountains5", 2)
                .stitch(TileTextureSpec.Stitch.BOTH, "mountains_naked", "mountains_snow_caps", "mountains_all"));
        tile(sets, "mountains_all", new Tile()
                .texture("overworld/snow/snow_caps", 2)
                .texture("overworld/mountains/mountains", 1)
                .texture("overworld/mountains/mountains2", 1)
                .texture("overworld/mountains/mountains3", 1)
                .texture("overworld/mountains/mountains4", 1)
                .texture("overworld/mountains/mountains5", 2)
                .stitch(TileTextureSpec.Stitch.BOTH, "mountains", "mountains_snow_caps", "mountains_naked"));
        tile(sets, "mountains_naked", new Tile()
                .texture("overworld/mountains/mountains", 2)
                .texture("overworld/mountains/mountains2", 2)
                .texture("overworld/mountains/mountains5", 1)
                .stitch(TileTextureSpec.Stitch.BOTH, "mountains", "mountains_snow_caps", "mountains_all"));
        tile(sets, "mountains_snow_caps", new Tile()
                .texture("overworld/mountains/mountains", 2)
                .texture("overworld/snow/snow_caps", 2)
                .texture("overworld/mountains/mountains5", 1)
                .stitch(TileTextureSpec.Stitch.BOTH, "mountains", "mountains_naked", "mountains_all"));
        tile(sets, "ow_grove", Tile.numbered("overworld/snow/ow_grove", 9));
        tile(sets, "ow_grove_slope", Tile.numbered("overworld/snow/ow_grove_slope", 9));
        tile(sets, "pines", Tile.numbered("overworld/taiga/pines", 3));
        tile(sets, "pines_hills", Tile.numbered("overworld/taiga/pines_hills", 3));
        tile(sets, "plateau_mesa", Tile.numbered("overworld/mountains/plateau_mesa", 2).stitch(TileTextureSpec.Stitch.BOTH, "plateau_mesa_trees", "plateau_savanna_m", "plateau_savanna"));
        tile(sets, "plateau_mesa_low", Tile.numbered("overworld/mountains/plateau_mesa_low", 2).stitch(TileTextureSpec.Stitch.BOTH, "plateau_mesa_trees_low"));
        tile(sets, "plateau_mesa_trees", Tile.of("overworld/mountains/plateau_trees", "overworld/mountains/plateau_mesa", "overworld/mountains/plateau_mesa2").stitch(TileTextureSpec.Stitch.BOTH, "plateau_mesa_low"));
        tile(sets, "plateau_mesa_trees_low", Tile.of("overworld/mountains/plateau_mesa_low", "overworld/mountains/plateau_mesa_low2", "overworld/mountains/plateau_trees_low").stitch(TileTextureSpec.Stitch.BOTH, "plateau_mesa_low"));
        tile(sets, "plateau_savanna", new Tile()
                .texture("overworld/mountains/plateau_grass", 2)
                .texture("overworld/mountains/plateau_grass2", 2)
                .texture("overworld/mountains/plateau_grass3", 2)
                .texture("overworld/mountains/plateau_savanna", 1)
                .texture("overworld/mountains/plateau_savanna2", 1)
                .texture("overworld/mountains/plateau_savanna3", 1)
                .stitch(TileTextureSpec.Stitch.BOTH, "plateau_mesa", "plateau_mesa_trees", "plateau_savanna_m"));
        tile(sets, "plateau_savanna_m", Tile.of("overworld/mountains/plateau_grass", "overworld/mountains/plateau_grass2", "overworld/mountains/plateau_grass3", "overworld/mountains/plateau_savanna2", "overworld/mountains/plateau_savanna3", "overworld/mountains/cliffs_clouds", "overworld/plains/savanna_cliffs_clouds", "overworld/plains/savanna_cliffs_clouds2", "overworld/plains/savanna_cliffs_clouds3").stitch(TileTextureSpec.Stitch.BOTH, "plateau_mesa", "plateau_mesa_trees", "plateau_savanna"));
        tile(sets, "ravine", Tile.numbered("overworld/mountains/ravine", 2));
        tile(sets, "snow", new Tile()
                .texture("overworld/snow/snow", 5)
                .texture("overworld/snow/snow1", 3)
                .texture("overworld/snow/snow2", 3)
                .texture("overworld/snow/snow3", 1)
                .texture("overworld/snow/snow4", 1)
                .texture("overworld/snow/snow5", 1)
                .texture("overworld/snow/snow6", 1)
                .stitch(TileTextureSpec.Stitch.BOTH, "snow_pines", "snow_hills", "ice_spikes", "snow_pines_hills", "ravine", "lava", "water")
                .flowInto("ice"));
        tile(sets, "snow_hills", Tile.numbered("overworld/snow/snow_hills", 2).flowInto("ice"));
        tile(sets, "snow_pines", Tile.numbered("overworld/snow/snow_pines", 3).flowInto("ice"));
        tile(sets, "snow_pines_hills", Tile.numbered("overworld/snow/snow_pines_hills", 3).stitch(TileTextureSpec.Stitch.BOTH, "snow", "snow_hills", "ice_spikes", "snow_pines_hills").flowInto("ice"));
        tile(sets, "snowy_beach", Tile.of("overworld/snow/snowy_beach").coast());
    }

    private static void declareOpenLand(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "bryce", new Tile()
                .texture("overworld/desert/bryce", 1)
                .texture("overworld/desert/bryce2", 1)
                .texture("overworld/desert/bryce3", 1)
                .texture("overworld/desert/bryce4", 1)
                .texture("overworld/desert/sand", 2)
                .texture("overworld/desert/sand2", 1)
                .texture("overworld/desert/sand3", 1));
        tile(sets, "desert", new Tile()
                .texture("overworld/desert/sand", 2)
                .texture("overworld/desert/sand2", 2)
                .texture("overworld/desert/sand3", 2)
                .texture("overworld/desert/sand_bushes", 2)
                .texture("overworld/desert/cacti", 1)
                .stitch(TileTextureSpec.Stitch.BOTH, "mesa", "bryce"));
        tile(sets, "mesa", Tile.of("overworld/desert/mesa", "overworld/desert/mesa2", "overworld/desert/mesa3", "overworld/desert/mesa4", "overworld/desert/sand_bushes"));
        tile(sets, "mushroom", Tile.numbered("overworld/plains/mushroom", 2));
        tile(sets, "ow_meadow", Tile.numbered("overworld/plains/ow_meadow", 3));
        tile(sets, "ow_meadow_hills", Tile.numbered("overworld/plains/ow_meadow_hills", 2));
        tile(sets, "ow_windswept_savanna", Tile.numbered("overworld/plains/ow_windswept_savanna", 3));
        tile(sets, "plains", Tile.numbered("overworld/plains/grass", 4).stitch(TileTextureSpec.Stitch.BOTH, "sunflowers"));
        tile(sets, "red_meadow", Tile.of("overworld/plains/red_meadow").water().stitch(TileTextureSpec.Stitch.BOTH, "#" + COAST, "swamp", "swamp_water"));
        tile(sets, "savanna", new Tile()
                .texture("overworld/plains/savanna", 1)
                .texture("overworld/plains/savanna2", 1)
                .texture("overworld/plains/savanna3", 1)
                .texture("overworld/plains/grass", 1)
                .texture("overworld/plains/grass2", 2)
                .texture("overworld/plains/grass3", 2)
                .texture("overworld/plains/grass4", 2));
        tile(sets, "savanna_cliffs", Tile.of("overworld/plains/savanna_cliffs", "overworld/plains/savanna_cliffs2", "overworld/plains/savanna_cliffs3", "overworld/mountains/cliffs"));
        tile(sets, "soul_sand_valley", Tile.of("overworld/desert/sand", "overworld/desert/sand2", "overworld/desert/sand_bushes"));
        tile(sets, "sunflowers", Tile.of("overworld/plains/sunflowers", "overworld/plains/sunflowers2", "overworld/plains/grass3", "overworld/plains/grass4").stitch(TileTextureSpec.Stitch.BOTH, "plains"));
    }

    private static void declareSift(BiConsumer<ResourceLocation, TileTextureSpec> sets) {
        tile(sets, "sift_coral_forest", Tile.numbered("sift/coral_forest/sift_coral_forest", 4).family(SIFT));
        tile(sets, "sift_coral_meadow", Tile.numbered("sift/coral_meadow/sift_coral_meadow", 4).family(SIFT));
        tile(sets, "sift_corrupted", Tile.numbered("sift/corrupted/sift_corrupted", 4).family(SIFT));
        tile(sets, "sift_organic_desert", Tile.numbered("sift/organic_desert/sift_organic_desert", 4).family(SIFT));
        tile(sets, "sift_overgrown_clearing", Tile.numbered("sift/overgrown_clearing/sift_overgrown_clearing", 4).family(SIFT));
        tile(sets, "sift_overgrown_forest", Tile.numbered("sift/overgrown_forest/sift_overgrown_forest", 4).family(SIFT));
        tile(sets, "sift_wastes", Tile.numbered("sift/wastes/sift_wastes", 4).family(SIFT));
    }

    private static void tile(BiConsumer<ResourceLocation, TileTextureSpec> sets, String name, Tile tile) {
        sets.accept(WanderersJournal.id(name), tile.spec.build());
    }

    private static final class Tile {

        private final TileTextureSpec.Builder spec = TileTextureSpec.builder();

        private static Tile of(String... textures) {
            Tile tile = new Tile();
            for (String texture : textures) tile.texture(texture, 1);
            return tile;
        }

        /** {@code base}, {@code base2} ... {@code base<count>}. */
        private static Tile numbered(String base, int count) {
            Tile tile = new Tile();
            tile.texture(base, 1);
            for (int i = 2; i <= count; i++) tile.texture(base + i, 1);
            return tile;
        }

        private static TileRef ref(String name) {
            return name.startsWith("#") ? TileRef.group(WanderersJournal.id(name.substring(1))) : TileRef.tile(WanderersJournal.id(name));
        }

        private static TileRef[] refs(String... names) {
            return Arrays.stream(names).map(Tile::ref).toArray(TileRef[]::new);
        }

        private Tile texture(String path, int weight) {
            spec.texture(WanderersJournal.id("textures/tiles/" + path + ".png"), weight);
            return this;
        }

        private Tile stitch(TileTextureSpec.Stitch stitching, String... tiles) {
            spec.stitch(stitching, refs(tiles));
            return this;
        }

        private Tile shore(String water) {
            spec.shore(ref(water));
            return this;
        }

        private Tile flowInto(String... waters) {
            spec.flowInto(refs(waters));
            return this;
        }

        private Tile family(String group) {
            spec.group(WanderersJournal.id(group));
            return stitch(TileTextureSpec.Stitch.BOTH, "#" + group);
        }

        /** Joins every water tile and flows into it, which dithers the two fills together near their seam. */
        private Tile water() {
            return family(WATER).flowInto("#" + WATER);
        }

        private Tile coast() {
            spec.group(WanderersJournal.id(COAST));
            return shore("#" + WATER).stitch(TileTextureSpec.Stitch.BOTH, "#" + WATER);
        }
    }
}
