package dev.elifian.journal.common.map.rules;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.datagen.CodecFilesProvider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;

public final class ShippedMapRules {

    private ShippedMapRules() {
    }

    public static void providers(PackOutput output, Consumer<DataProvider> providers) {
        providers.accept(new CodecFilesProvider<>(output, PackOutput.Target.DATA_PACK, "wanderers_journal/biome_tiles", BiomeRule.FILE_CODEC, ShippedMapRules::biomeTiles));
        providers.accept(new CodecFilesProvider<>(output, PackOutput.Target.DATA_PACK, "wanderers_journal/structure_tiles", StructureRule.FILE_CODEC, ShippedMapRules::structureTiles));
        providers.accept(new CodecFilesProvider<>(output, PackOutput.Target.DATA_PACK, "wanderers_journal/tile_triggers", TileTrigger.CODEC, ShippedMapRules::tileTriggers));
    }

    private static void biomeTiles(BiConsumer<ResourceLocation, List<BiomeRule>> files) {
        files.accept(WanderersJournal.id("astral_dimension"), astralDimension());
        files.accept(WanderersJournal.id("create_abyss"), createAbyss());
        files.accept(WanderersJournal.id("fallback"), fallback());
        files.accept(WanderersJournal.id("fightsfrights"), fightsfrights());
        files.accept(WanderersJournal.id("hybrid_aquatic"), hybridAquatic());
        files.accept(WanderersJournal.id("minecraft"), minecraft());
        files.accept(WanderersJournal.id("netherexp"), netherexp());
        files.accept(WanderersJournal.id("thaumaturge"), thaumaturge());
        files.accept(WanderersJournal.id("the_beyond"), theBeyond());
        files.accept(WanderersJournal.id("the_sift"), theSift());
    }

    private static void structureTiles(BiConsumer<ResourceLocation, List<StructureRule>> files) {
        files.accept(WanderersJournal.id("nether_fortress"), netherFortressPieces());
        files.accept(WanderersJournal.id("village"), villagePieces());
    }

    private static void tileTriggers(BiConsumer<ResourceLocation, TileTrigger> triggers) {
        triggers.accept(WanderersJournal.id("malum_blight"), new TileTrigger(List.of(blockTag("consort", "atlas_blight")), 8, WanderersJournal.id("malum_blight"), 100, List.of()));
        triggers.accept(WanderersJournal.id("thaumaturge_taint"), new TileTrigger(List.of(blockTag("consort", "atlas_taint")), 8, WanderersJournal.id("thaumaturge_taint"), 100, List.of("thaumaturge")));
    }

    private static List<BiomeRule> astralDimension() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("astral_amethyst_meadow", "astral_dimension:amethyst_meadow"));
        rules.add(rule("astral_astral_badlands", "astral_dimension:astral_badlands"));
        rules.add(rule("astral_coral_spines", "astral_dimension:coral_spines"));
        rules.add(rule("astral_dark_hive", "astral_dimension:dark_hive"));
        rules.add(rule("astral_dead_coral_reef", "astral_dimension:dead_coral_reef"));
        rules.add(rule("astral_electric_swamp", "astral_dimension:electric_swamp"));
        rules.add(rule("astral_faded_electric_swamp", "astral_dimension:faded_electric_swamp"));
        rules.add(rule("astral_fiery_birch_forest", "astral_dimension:fiery_birch_forest"));
        rules.add(rule("astral_fiery_forest", "astral_dimension:fiery_forest"));
        rules.add(rule("astral_frozen_harsh_barrens", "astral_dimension:frozen_harsh_barrens"));
        rules.add(rule("astral_frozen_postrum_reef", "astral_dimension:frozen_postrum_reef"));
        rules.add(rule("astral_lunar_canyon", "astral_dimension:lunar_canyon"));
        rules.add(rule("astral_pyrite_lunar_fields", "astral_dimension:pyrite_lunar_fields"));
        rules.add(rule("astral_sick_woods", "astral_dimension:sick_woods"));
        rules.add(rule("astral_sludgy_wasteland", "astral_dimension:sludgy_wasteland"));
        rules.add(rule("astral_soul_fiery_forest", "astral_dimension:soul_fiery_forest"));
        rules.add(rule("astral_synapse", "astral_dimension:synapse"));
        rules.add(rule("astral_void_postrum_reef", "astral_dimension:void_postrum_reef"));
        return rules;
    }

    private static List<BiomeRule> createAbyss() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("astral_abyss", "create_abyss:abyss"));
        return rules;
    }

    private static List<BiomeRule> fallback() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(hillsAndPeaks(-36, "birch", "birch_hills", "mountains", "#c:is_birch_forest"));
        rules.add(rule(-10, "end_void", "#c:is_void"));
        rules.add(rule(-11, "end_island", "#c:is_end", "#minecraft:is_end"));
        rules.add(rule(-15, "nether_wastes", "#c:is_nether", "#minecraft:is_nether"));
        rules.add(rule(-20, "mushroom", "#c:is_mushroom"));
        rules.add(rule(-21, "ice", "#c:is_aquatic_icy"));
        rules.add(rule(-22, "deep_ocean", "#c:is_deep_ocean", "#minecraft:is_deep_ocean"));
        rules.add(rule(-23, "water", "#c:is_ocean", "#minecraft:is_ocean"));
        rules.add(rule(-24, "ow_river", "#c:is_river", "#minecraft:is_river"));
        rules.add(rule(-25, "rock_shore", "#c:is_stony_shores"));
        rules.add(rule(-26, "shore", "#c:is_beach", "#minecraft:is_beach"));
        rules.add(hills(-27, "swamp", "swamp_hills", "#c:is_swamp"));
        rules.add(hillsAndPeaks(-28, "jungle", "jungle_hills", "mountains", "#c:is_jungle", "#minecraft:is_jungle"));
        rules.add(hills(-29, "mesa", "plateau_mesa", "#c:is_badlands", "#minecraft:is_badlands"));
        rules.add(hillsAndPeaks(-30, "desert", "desert_hills", "mountains_naked", "#c:is_desert"));
        rules.add(hills(-31, "savanna", "savanna_cliffs", "#c:is_savanna", "#minecraft:is_savanna"));
        rules.add(hillsAndPeaks(-32, "snow", "snow_hills", "mountains_snow_caps", "#c:is_icy", "#c:is_snowy"));
        rules.add(rule(-33, "mountains", "#c:is_mountain", "#minecraft:is_mountain"));
        rules.add(hills(-34, "hills", "mountains_naked", "#c:is_hill", "#c:is_windswept", "#minecraft:is_hill"));
        rules.add(hillsAndPeaks(-35, "pines", "pines_hills", "mountains", "#c:is_taiga", "#minecraft:is_taiga"));
        rules.add(hillsAndPeaks(-37, "forest_flowers", "forest_hills", "mountains", "#c:is_flower_forest"));
        rules.add(hillsAndPeaks(-38, "forest", "forest_hills", "mountains", "#c:is_forest"));
        rules.add(hillsAndPeaks(-39, "plains", "hills", "mountains_naked", "#c:is_plains"));
        rules.add(rule(-40, "cave_walls", "#c:is_cave", "#c:is_underground"));
        rules.add(hillsAndPeaks(-41, "desert", "desert_hills", "mountains_naked", "#c:is_sandy"));
        rules.add(hillsAndPeaks(-42, "forest", "forest_hills", "mountains", "#c:is_dense_vegetation"));
        rules.add(hillsAndPeaks(-100, "plains", "hills", "mountains_naked", "#c:is_overworld", "#minecraft:is_overworld"));
        return rules;
    }

    private static List<BiomeRule> fightsfrights() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("nether_hive", "fightsfrights:bug_den"));
        return rules;
    }

    private static List<BiomeRule> hybridAquatic() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("coral_reef", "hybrid_aquatic:coral_reef"));
        rules.add(rule("deep_coral_reef", "hybrid_aquatic:deep_coral_reef", "hybrid_aquatic:tropical_deep_coral_reef"));
        rules.add(rule("ow_deep_warm_ocean", "hybrid_aquatic:deep_warm_ocean"));
        rules.add(rule("ow_tropical_river", "hybrid_aquatic:tropical_river"));
        rules.add(rule("red_meadow", "hybrid_aquatic:red_meadow"));
        rules.add(rule("seagrass_bed", "hybrid_aquatic:seagrass_bed"));
        rules.add(rule("tide_pools", "hybrid_aquatic:tide_pools"));
        rules.add(rule("trench", "hybrid_aquatic:cold_trench", "hybrid_aquatic:frozen_trench", "hybrid_aquatic:lukewarm_trench", "hybrid_aquatic:trench", "hybrid_aquatic:warm_trench"));
        return rules;
    }

    private static List<BiomeRule> minecraft() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("bamboo_jungle", "minecraft:bamboo_jungle"));
        rules.add(rule("basalt_deltas", "minecraft:basalt_deltas"));
        rules.add(rule("birch", "minecraft:birch_forest"));
        rules.add(rule("bryce", "minecraft:eroded_badlands"));
        rules.add(rule("cherry_grove", "minecraft:cherry_grove"));
        rules.add(rule("cold_ocean", "minecraft:cold_ocean"));
        rules.add(rule("dark_forest", "minecraft:dark_forest"));
        rules.add(rule("deep_frozen_ocean", "minecraft:deep_frozen_ocean", "minecraft:frozen_ocean"));
        rules.add(rule("deep_ocean", "minecraft:deep_cold_ocean", "minecraft:deep_lukewarm_ocean", "minecraft:deep_ocean"));
        rules.add(rule("desert", "minecraft:desert"));
        rules.add(rule("end_island", "minecraft:end_barrens", "minecraft:end_midlands", "minecraft:small_end_islands", "minecraft:the_end"));
        rules.add(rule("end_island_plants", "minecraft:end_highlands"));
        rules.add(rule("end_void", "minecraft:the_void"));
        rules.add(hillsAndPeaks(0, "forest", "forest_hills", "mountains", "minecraft:forest"));
        rules.add(rule("gravelly_hills", "minecraft:windswept_gravelly_hills"));
        rules.add(rule("hills", "minecraft:windswept_hills"));
        rules.add(rule("ice", "minecraft:frozen_river"));
        rules.add(rule("ice_spikes", "minecraft:ice_spikes"));
        rules.add(rule("jungle", "minecraft:jungle"));
        rules.add(hillsAndPeaks(0, "jungle_edge", "jungle_edge_hills", "mountains", "minecraft:sparse_jungle"));
        rules.add(rule("mangrove", "minecraft:mangrove_swamp"));
        rules.add(hillsAndPeaks(0, "mega_spruce", "mega_spruce_hills", "mountains", "minecraft:old_growth_spruce_taiga"));
        rules.add(hillsAndPeaks(0, "mega_taiga", "mega_taiga_hills", "mountains", "minecraft:old_growth_pine_taiga"));
        rules.add(rule("mesa", "minecraft:badlands"));
        rules.add(rule("mountains_naked", "minecraft:stony_peaks"));
        rules.add(rule("mountains_snow_caps", "minecraft:frozen_peaks", "minecraft:jagged_peaks", "minecraft:snowy_slopes"));
        rules.add(rule("mushroom", "minecraft:mushroom_fields"));
        rules.add(rule("nether_crimson_forest", "minecraft:crimson_forest"));
        rules.add(rule("nether_soul_sand_valley", "minecraft:soul_sand_valley"));
        rules.add(rule("nether_warped_forest", "minecraft:warped_forest"));
        rules.add(rule("nether_wastes", "minecraft:nether_wastes"));
        rules.add(hillsAndPeaks(0, "ow_flower_forest", "ow_flower_forest_hills", "mountains", "minecraft:flower_forest"));
        rules.add(hills(0, "ow_grove", "ow_grove_slope", "minecraft:grove"));
        rules.add(rule("ow_lukewarm_ocean", "minecraft:lukewarm_ocean"));
        rules.add(rule("ow_river", "minecraft:river"));
        rules.add(rule("ow_warm_ocean", "minecraft:warm_ocean"));
        rules.add(rule("ow_windswept_forest", "minecraft:windswept_forest"));
        rules.add(rule("ow_windswept_savanna", "minecraft:windswept_savanna"));
        rules.add(rule("pines", "minecraft:taiga"));
        rules.add(hillsAndPeaks(0, "plains", "hills", "mountains_naked", "minecraft:plains"));
        rules.add(hillsAndPeaks(0, "plains", "hills", "mountains", "minecraft:meadow"));
        rules.add(rule("plateau_mesa_trees", "minecraft:wooded_badlands"));
        rules.add(rule("rock_shore", "minecraft:stony_shore"));
        rules.add(rule("savanna", "minecraft:savanna"));
        rules.add(rule("savanna_cliffs", "minecraft:savanna_plateau"));
        rules.add(rule("shore", "minecraft:beach"));
        rules.add(hillsAndPeaks(0, "snow", "snow_hills", "mountains_snow_caps", "minecraft:snowy_plains"));
        rules.add(rule("snow_pines", "minecraft:snowy_taiga"));
        rules.add(rule("snowy_beach", "minecraft:snowy_beach"));
        rules.add(rule("sunflowers", "minecraft:sunflower_plains"));
        rules.add(rule("swamp", "minecraft:swamp"));
        rules.add(hillsAndPeaks(0, "tall_birch", "tall_birch_hills", "mountains", "minecraft:old_growth_birch_forest"));
        rules.add(rule("water", "minecraft:ocean"));
        return rules;
    }

    private static List<BiomeRule> netherexp() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("nether_black_ice_glaciers", "netherexp:black_ice_glaciers"));
        return rules;
    }

    private static List<BiomeRule> thaumaturge() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("beyond_eldritch", "thaumaturge:eldritch"));
        rules.add(rule("eerie", "thaumaturge:eerie"));
        rules.add(rule("magical_forest", "thaumaturge:magical_forest"));
        rules.add(rule("tainted_lands", "thaumaturge:tainted_lands"));
        return rules;
    }

    private static List<BiomeRule> theBeyond() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("beyond_attracta_expanse", "the_beyond:attracta_expanse"));
        rules.add(rule("beyond_chestral_hollows", "the_beyond:chestral_hollows"));
        rules.add(rule("beyond_fumarole_uplands", "the_beyond:fumarole_uplands"));
        rules.add(rule("beyond_lustrous_echoes", "the_beyond:lustrous_echoes"));
        rules.add(rule("beyond_peer_lands", "the_beyond:peer_lands"));
        rules.add(rule("beyond_the_paths", "the_beyond:the_paths"));
        rules.add(rule("end_void", "the_beyond:true_void"));
        return rules;
    }

    private static List<BiomeRule> theSift() {
        List<BiomeRule> rules = new ArrayList<>();
        rules.add(rule("mountains_snow_caps", "the_sift:ichor_snowy_peaks"));
        rules.add(rule("sift_coral_forest", "the_sift:coral_forest"));
        rules.add(rule("sift_coral_meadow", "the_sift:coral_meadow"));
        rules.add(rule("sift_corrupted", "the_sift:corrupted_sift"));
        rules.add(rule("sift_organic_desert", "the_sift:organic_desert"));
        rules.add(rule("sift_overgrown_clearing", "the_sift:overgrown_clearing"));
        rules.add(rule("sift_overgrown_forest", "the_sift:overgrown_forest"));
        rules.add(rule("sift_wastes", "the_sift:sift_wastes"));
        return rules;
    }

    private static List<StructureRule> netherFortressPieces() {
        List<StructureRule> rules = new ArrayList<>();
        rules.add(new Structure(160).pieces("", "nemt").tile("nether_throne"));
        rules.add(new Structure(150).pieces("", "nesr").tile("nether_tower"));
        rules.add(new Structure(150).pieces("", "necsr").tile("nether_fort_stairs"));
        rules.add(new Structure(140).pieces("", "nerc").tile("nether_bridge_gate"));
        rules.add(new Structure(130).pieces("", "nectb", "nesclt", "nesc", "nescrt", "nestart").tile("nether_wall"));
        rules.add(new Structure(130).pieces("", "nece").tile("nether_hall"));
        rules.add(new Structure(120).pieces("", "nebcr").tile("nether_bridge"));
        rules.add(new Structure(110).pieces("", "nebef").span("nether_bridge_end_x", "nether_bridge_end_z"));
        rules.add(new Structure(100).pieces("", "nebs").span("nether_bridge_x", "nether_bridge_z"));
        return rules;
    }

    private static List<StructureRule> villagePieces() {
        List<StructureRule> rules = new ArrayList<>();
        addVillageStreetsAndFarms(rules);
        addVillageHomes(rules);
        addVillageLandmarks(rules);
        addTaggedVillagePieces(rules);
        return rules;
    }

    // Village mods (Grand Capitals, CTOV, Towns and Towers) add their structures to #minecraft:village under their own template names,
    // so their pieces match by words of the template's file name and folder. These stay below the vanilla piece rules (80-130).
    private static void addTaggedVillagePieces(List<StructureRule> rules) {
        rules.add(new Structure(60).village().words("well", "fountain", "meeting", "center", "centers", "centre", "plaza", "market").tile("well"));
        rules.add(new Structure(55).village().words("church", "temple", "chapel", "cathedral", "shrine", "sanctuary").tile("church"));
        rules.add(new Structure(55).village().words("smith", "smithy", "blacksmith", "armorer", "armourer", "weaponsmith", "toolsmith", "forge").tile("smithy"));
        rules.add(new Structure(55).village().words("butcher", "butchers").tile("butchers_shop"));
        rules.add(new Structure(55).village().words("library", "librarian", "cartographer", "fletcher", "fisher", "fisherman", "mason", "masons", "shepherd", "tannery", "leatherworker", "cleric", "stable").tile("library"));
        rules.add(new Structure(50).village().words("farm", "farms", "field", "fields", "crops", "pen", "animal", "animals", "coop", "barn", "orchard", "vineyard").tile("farmland_small"));
        rules.add(new Structure(40).village().words("lamp", "lamppost", "torch", "lantern").tile("village_torch"));
        rules.add(new Structure(35).village().words("hut", "tent", "igloo").tile("hut"));
        rules.add(new Structure(30).village().words("house", "houses", "home", "homes", "cottage", "worker", "jobsite", "professions", "inn", "tavern", "shop", "bakery").tile("house_small"));
        rules.add(new Structure(20).village().words("road", "roads", "street", "streets", "path", "paths", "avenue", "alley", "crossroad", "crossroads", "straight", "corner", "turn").tiles("village_path_x", "village_path_z"));
    }

    private static void addVillageStreetsAndFarms(List<StructureRule> rules) {
        rules.add(new Structure(90)
                .pieces("village/desert/streets/", "corner_01", "corner_02", "crossroad_01", "crossroad_02", "crossroad_03", "square_01", "square_02", "straight_01", "straight_02", "straight_03", "turn_01")
                .pieces("village/desert/zombie/streets/", "corner_01", "corner_02", "crossroad_01", "crossroad_02", "crossroad_03", "square_01", "square_02", "straight_01", "straight_02", "straight_03", "turn_01")
                .pieces("village/plains/streets/", "corner_01", "corner_02", "corner_03", "crossroad_01", "crossroad_02", "crossroad_03", "crossroad_04", "crossroad_05", "crossroad_06", "straight_01", "straight_02", "straight_03", "straight_04", "straight_05", "straight_06", "turn_01")
                .pieces("village/plains/zombie/streets/", "corner_01", "corner_02", "corner_03", "crossroad_01", "crossroad_02", "crossroad_03", "crossroad_04", "crossroad_05", "crossroad_06", "straight_01", "straight_02", "straight_03", "straight_04", "straight_05", "straight_06", "turn_01")
                .pieces("village/savanna/streets/", "corner_01", "corner_03", "crossroad_02", "crossroad_03", "crossroad_04", "crossroad_05", "crossroad_06", "crossroad_07", "split_01", "split_02", "straight_02", "straight_04", "straight_05", "straight_06", "straight_08", "straight_09", "straight_10", "straight_11", "turn_01")
                .pieces("village/savanna/zombie/streets/", "corner_01", "corner_03", "crossroad_02", "crossroad_03", "crossroad_04", "crossroad_05", "crossroad_06", "crossroad_07", "split_01", "split_02", "straight_02", "straight_04", "straight_05", "straight_06", "straight_08", "straight_09", "straight_10", "straight_11", "turn_01")
                .pieces("village/snowy/streets/", "corner_01", "corner_02", "corner_03", "crossroad_01", "crossroad_02", "crossroad_03", "crossroad_04", "crossroad_05", "crossroad_06", "square_01", "straight_01", "straight_02", "straight_03", "straight_04", "straight_06", "straight_08", "turn_01")
                .pieces("village/snowy/zombie/streets/", "corner_01", "corner_02", "corner_03", "crossroad_01", "crossroad_02", "crossroad_03", "crossroad_04", "crossroad_05", "crossroad_06", "square_01", "straight_01", "straight_02", "straight_03", "straight_04", "straight_06", "straight_08", "turn_01")
                .pieces("village/taiga/streets/", "corner_01", "corner_02", "corner_03", "crossroad_01", "crossroad_02", "crossroad_03", "crossroad_04", "crossroad_05", "crossroad_06", "straight_01", "straight_02", "straight_03", "straight_04", "straight_05", "straight_06", "turn_01")
                .pieces("village/taiga/zombie/streets/", "corner_01", "corner_02", "corner_03", "crossroad_01", "crossroad_02", "crossroad_03", "crossroad_04", "crossroad_05", "crossroad_06", "straight_01", "straight_02", "straight_03", "straight_04", "straight_05", "straight_06", "turn_01")
                .tiles("village_path_x", "village_path_z"));
        rules.add(new Structure(110)
                .pieces("village/desert/houses/", "desert_butcher_shop_1")
                .pieces("village/plains/houses/", "plains_butcher_shop_1", "plains_butcher_shop_2")
                .pieces("village/plains/zombie/houses/", "plains_butcher_shop_2")
                .pieces("village/savanna/houses/", "savanna_butchers_shop_1", "savanna_butchers_shop_2")
                .pieces("village/snowy/houses/", "snowy_butchers_shop_1", "snowy_butchers_shop_2")
                .pieces("village/taiga/houses/", "taiga_butcher_shop_1")
                .tile("butchers_shop"));
        rules.add(new Structure(110)
                .pieces("village/desert/houses/", "desert_temple_1", "desert_temple_2")
                .pieces("village/plains/houses/", "plains_temple_3", "plains_temple_4")
                .pieces("village/savanna/houses/", "savanna_temple_1", "savanna_temple_2")
                .pieces("village/snowy/houses/", "snowy_temple_1")
                .pieces("village/taiga/houses/", "taiga_temple_1")
                .pieces("village/taiga/zombie/houses/", "taiga_temple_1")
                .tile("church"));
        rules.add(new Structure(111)
                .pieces("village/desert/houses/", "desert_large_farm_1")
                .pieces("village/plains/houses/", "plains_large_farm_1")
                .pieces("village/savanna/houses/", "savanna_large_farm_1", "savanna_large_farm_2")
                .pieces("village/savanna/zombie/houses/", "savanna_large_farm_2")
                .pieces("village/taiga/houses/", "taiga_large_farm_1", "taiga_large_farm_2")
                .pieces("village/taiga/zombie/houses/", "taiga_large_farm_2")
                .tile("farmland_large"));
        rules.add(new Structure(110)
                .pieces("village/desert/houses/", "desert_animal_pen_1", "desert_animal_pen_2", "desert_farm_1", "desert_farm_2")
                .pieces("village/plains/houses/", "plains_animal_pen_1", "plains_animal_pen_2", "plains_animal_pen_3", "plains_small_farm_1")
                .pieces("village/plains/zombie/houses/", "plains_animal_pen_3")
                .pieces("village/savanna/houses/", "savanna_animal_pen_1", "savanna_animal_pen_2", "savanna_animal_pen_3", "savanna_small_farm")
                .pieces("village/savanna/zombie/houses/", "savanna_animal_pen_2", "savanna_animal_pen_3")
                .pieces("village/snowy/houses/", "snowy_animal_pen_1", "snowy_animal_pen_2", "snowy_farm_1", "snowy_farm_2")
                .pieces("village/taiga/houses/", "taiga_animal_pen_1", "taiga_small_farm_1")
                .tile("farmland_small"));
    }

    private static void addVillageHomes(List<StructureRule> rules) {
        rules.add(new Structure(100)
                .pieces("village/desert/houses/", "desert_small_house_1", "desert_small_house_2", "desert_small_house_3", "desert_small_house_4", "desert_small_house_5", "desert_small_house_6", "desert_small_house_7", "desert_small_house_8")
                .pieces("village/desert/zombie/houses/", "desert_small_house_1", "desert_small_house_2", "desert_small_house_3", "desert_small_house_4", "desert_small_house_5", "desert_small_house_6", "desert_small_house_7", "desert_small_house_8")
                .pieces("village/plains/houses/", "plains_small_house_1", "plains_small_house_2", "plains_small_house_3", "plains_small_house_4", "plains_small_house_5", "plains_small_house_6", "plains_small_house_7", "plains_small_house_8")
                .pieces("village/plains/zombie/houses/", "plains_small_house_1", "plains_small_house_2", "plains_small_house_3", "plains_small_house_4", "plains_small_house_5", "plains_small_house_6", "plains_small_house_7", "plains_small_house_8")
                .pieces("village/savanna/houses/", "savanna_small_house_1", "savanna_small_house_2", "savanna_small_house_3", "savanna_small_house_4", "savanna_small_house_5", "savanna_small_house_6", "savanna_small_house_7", "savanna_small_house_8")
                .pieces("village/savanna/zombie/houses/", "savanna_small_house_1", "savanna_small_house_2", "savanna_small_house_3", "savanna_small_house_4", "savanna_small_house_5", "savanna_small_house_6", "savanna_small_house_7", "savanna_small_house_8")
                .pieces("village/snowy/houses/", "snowy_small_house_1", "snowy_small_house_2", "snowy_small_house_3", "snowy_small_house_4", "snowy_small_house_5", "snowy_small_house_6", "snowy_small_house_7", "snowy_small_house_8")
                .pieces("village/snowy/zombie/houses/", "snowy_small_house_1", "snowy_small_house_2", "snowy_small_house_3", "snowy_small_house_4", "snowy_small_house_5", "snowy_small_house_6", "snowy_small_house_7", "snowy_small_house_8")
                .pieces("village/taiga/houses/", "taiga_small_house_1", "taiga_small_house_2", "taiga_small_house_3", "taiga_small_house_4", "taiga_small_house_5")
                .pieces("village/taiga/zombie/houses/", "taiga_small_house_1", "taiga_small_house_2", "taiga_small_house_3", "taiga_small_house_4", "taiga_small_house_5")
                .tile("hut"));
        rules.add(new Structure(100).pieces("village/plains/houses/", "plains_big_house_1").pieces("village/plains/zombie/houses/", "plains_big_house_1").tile("l_house"));
        rules.add(new Structure(110)
                .pieces("village/desert/houses/", "desert_library_1")
                .pieces("village/plains/houses/", "plains_library_1", "plains_library_2")
                .pieces("village/savanna/houses/", "savanna_library_1")
                .pieces("village/snowy/houses/", "snowy_library_1")
                .pieces("village/taiga/houses/", "taiga_library_1")
                .pieces("village/taiga/zombie/houses/", "taiga_library_1")
                .tile("library"));
        rules.add(new Structure(95)
                .pieces("village/desert/houses/", "desert_armorer_1", "desert_cartographer_house_1", "desert_fisher_1", "desert_fletcher_house_1", "desert_mason_1", "desert_shepherd_house_1", "desert_tannery_1")
                .pieces("village/plains/houses/", "plains_accessory_1", "plains_armorer_house_1", "plains_cartographer_1", "plains_fisher_cottage_1", "plains_fletcher_house_1", "plains_masons_house_1", "plains_meeting_point_4", "plains_meeting_point_5", "plains_shepherds_house_1", "plains_stable_1", "plains_stable_2", "plains_tannery_1")
                .pieces("village/plains/zombie/houses/", "plains_fletcher_house_1", "plains_meeting_point_4", "plains_meeting_point_5", "plains_shepherds_house_1", "plains_stable_1")
                .pieces("village/savanna/houses/", "savanna_armorer_1", "savanna_cartographer_1", "savanna_fisher_cottage_1", "savanna_fletcher_house_1", "savanna_mason_1", "savanna_shepherd_1", "savanna_tannery_1")
                .pieces("village/snowy/houses/", "snowy_armorer_house_1", "snowy_armorer_house_2", "snowy_cartographer_house_1", "snowy_fisher_cottage", "snowy_fletcher_house_1", "snowy_masons_house_1", "snowy_masons_house_2", "snowy_shepherds_house_1", "snowy_tannery_1")
                .pieces("village/taiga/houses/", "taiga_armorer_2", "taiga_armorer_house_1", "taiga_cartographer_house_1", "taiga_fisher_cottage_1", "taiga_fletcher_house_1", "taiga_masons_house_1", "taiga_shepherds_house_1", "taiga_tannery_1")
                .pieces("village/taiga/zombie/houses/", "taiga_cartographer_house_1", "taiga_fisher_cottage_1", "taiga_shepherds_house_1")
                .tile("library"));
        rules.add(new Structure(100)
                .pieces("village/desert/houses/", "desert_medium_house_1", "desert_medium_house_2")
                .pieces("village/desert/zombie/houses/", "desert_medium_house_1", "desert_medium_house_2")
                .pieces("village/plains/houses/", "plains_medium_house_1", "plains_medium_house_2")
                .pieces("village/plains/zombie/houses/", "plains_medium_house_1", "plains_medium_house_2")
                .pieces("village/savanna/houses/", "savanna_medium_house_1", "savanna_medium_house_2")
                .pieces("village/savanna/zombie/houses/", "savanna_medium_house_1", "savanna_medium_house_2")
                .pieces("village/snowy/houses/", "snowy_medium_house_1", "snowy_medium_house_2", "snowy_medium_house_3")
                .pieces("village/snowy/zombie/houses/", "snowy_medium_house_1", "snowy_medium_house_2", "snowy_medium_house_3")
                .pieces("village/taiga/houses/", "taiga_medium_house_1", "taiga_medium_house_2", "taiga_medium_house_3", "taiga_medium_house_4")
                .pieces("village/taiga/zombie/houses/", "taiga_medium_house_1", "taiga_medium_house_2", "taiga_medium_house_3", "taiga_medium_house_4")
                .tile("house_small"));
        rules.add(new Structure(110)
                .pieces("village/desert/houses/", "desert_tool_smith_1", "desert_weaponsmith_1")
                .pieces("village/plains/houses/", "plains_tool_smith_1", "plains_weaponsmith_1")
                .pieces("village/savanna/houses/", "savanna_tool_smith_1", "savanna_weaponsmith_1", "savanna_weaponsmith_2")
                .pieces("village/snowy/houses/", "snowy_tool_smith_1", "snowy_weapon_smith_1")
                .pieces("village/taiga/houses/", "taiga_tool_smith_1", "taiga_weaponsmith_1", "taiga_weaponsmith_2")
                .pieces("village/taiga/zombie/houses/", "taiga_tool_smith_1", "taiga_weaponsmith_2")
                .tile("smithy"));
    }

    private static void addVillageLandmarks(List<StructureRule> rules) {
        rules.add(new Structure(80)
                .pieces("village/desert/", "desert_lamp_1")
                .pieces("village/plains/", "plains_lamp_1")
                .pieces("village/savanna/", "savanna_lamp_post_01")
                .pieces("village/snowy/", "snowy_lamp_post_01", "snowy_lamp_post_02", "snowy_lamp_post_03")
                .pieces("village/taiga/", "taiga_lamp_post_1")
                .tile("village_torch"));
        rules.add(new Structure(130)
                .pieces("village/desert/town_centers/", "desert_meeting_point_1", "desert_meeting_point_2", "desert_meeting_point_3")
                .pieces("village/desert/zombie/town_centers/", "desert_meeting_point_1", "desert_meeting_point_2", "desert_meeting_point_3")
                .pieces("village/plains/town_centers/", "plains_fountain_01", "plains_meeting_point_1", "plains_meeting_point_2", "plains_meeting_point_3")
                .pieces("village/plains/zombie/town_centers/", "plains_fountain_01", "plains_meeting_point_1", "plains_meeting_point_2", "plains_meeting_point_3")
                .pieces("village/savanna/town_centers/", "savanna_meeting_point_1", "savanna_meeting_point_2", "savanna_meeting_point_3", "savanna_meeting_point_4")
                .pieces("village/savanna/zombie/town_centers/", "savanna_meeting_point_1", "savanna_meeting_point_2", "savanna_meeting_point_3", "savanna_meeting_point_4")
                .pieces("village/snowy/town_centers/", "snowy_meeting_point_1", "snowy_meeting_point_2", "snowy_meeting_point_3")
                .pieces("village/snowy/zombie/town_centers/", "snowy_meeting_point_1", "snowy_meeting_point_2", "snowy_meeting_point_3")
                .pieces("village/taiga/town_centers/", "taiga_meeting_point_1", "taiga_meeting_point_2")
                .pieces("village/taiga/zombie/town_centers/", "taiga_meeting_point_1", "taiga_meeting_point_2")
                .tile("well"));
    }

    private static BiomeRule rule(String tile, String... biomes) {
        return rule(0, tile, biomes);
    }

    private static BiomeRule rule(int priority, String tile, String... biomes) {
        return new BiomeRule(matchers(biomes), WanderersJournal.id(tile), Optional.empty(), Optional.empty(), priority);
    }

    private static BiomeRule hills(int priority, String tile, String hills, String... biomes) {
        return new BiomeRule(matchers(biomes), WanderersJournal.id(tile), Optional.of(WanderersJournal.id(hills)), Optional.empty(), priority);
    }

    private static BiomeRule hillsAndPeaks(int priority, String tile, String hills, String peaks, String... biomes) {
        return new BiomeRule(matchers(biomes), WanderersJournal.id(tile), Optional.of(WanderersJournal.id(hills)), Optional.of(WanderersJournal.id(peaks)), priority);
    }

    private static List<BiomeMatcher> matchers(String... biomes) {
        return Arrays.stream(biomes).map(biome -> BiomeMatcher.parse(biome).getOrThrow()).toList();
    }

    private static BlockMatcher blockTag(String namespace, String path) {
        return new BlockMatcher(TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(namespace, path)), null);
    }

    private static final class Structure {

        private final int priority;
        private final List<ResourceLocation> pieces = new ArrayList<>();
        private final List<String> words = new ArrayList<>();
        private final List<ExtraCodecs.TagOrElementLocation> structures = new ArrayList<>();

        private Structure(int priority) {
            this.priority = priority;
        }

        private Structure pieces(String folder, String... names) {
            for (String name : names) pieces.add(ResourceLocation.withDefaultNamespace(folder + name));
            return this;
        }

        private Structure words(String... pieceWords) {
            words.addAll(Arrays.asList(pieceWords));
            return this;
        }

        private Structure village() {
            structures.add(new ExtraCodecs.TagOrElementLocation(ResourceLocation.withDefaultNamespace("village"), true));
            return this;
        }

        private StructureRule tile(String tile) {
            return new StructureRule(List.copyOf(pieces), List.copyOf(words), List.copyOf(structures), Optional.of(WanderersJournal.id(tile)), Optional.empty(), Optional.empty(), false, priority);
        }

        private StructureRule tiles(String tileX, String tileZ) {
            return new StructureRule(List.copyOf(pieces), List.copyOf(words), List.copyOf(structures), Optional.empty(), Optional.of(WanderersJournal.id(tileX)), Optional.of(WanderersJournal.id(tileZ)), false, priority);
        }

        private StructureRule span(String tileX, String tileZ) {
            return new StructureRule(List.copyOf(pieces), List.copyOf(words), List.copyOf(structures), Optional.empty(), Optional.of(WanderersJournal.id(tileX)), Optional.of(WanderersJournal.id(tileZ)), true, priority);
        }
    }
}
