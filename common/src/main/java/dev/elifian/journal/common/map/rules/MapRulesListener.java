package dev.elifian.journal.common.map.rules;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.data.DataFiles;
import dev.elifian.journal.common.platform.Services;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class MapRulesListener extends SimplePreparableReloadListener<MapRules> {

    private static final FileToIdConverter BIOME_TILES = FileToIdConverter.json("wanderers_journal/biome_tiles");
    private static final FileToIdConverter TILE_TRIGGERS = FileToIdConverter.json("wanderers_journal/tile_triggers");
    private static final FileToIdConverter STRUCTURE_TILES = FileToIdConverter.json("wanderers_journal/structure_tiles");

    @Override
    protected MapRules prepare(ResourceManager manager, ProfilerFiller profiler) {
        return read(manager);
    }

    public static MapRules read(ResourceManager manager) {
        List<BiomeRule> biomes = load(manager, BIOME_TILES, BiomeRule.FILE_CODEC);
        List<TileTrigger> triggers = load(manager, TILE_TRIGGERS, TileTrigger.FILE_CODEC);
        List<StructureRule> structures = load(manager, STRUCTURE_TILES, StructureRule.FILE_CODEC);
        return new MapRules(biomes, triggers, structures);
    }

    public static MapRules shipped() {
        PackLocationInfo location = new PackLocationInfo(WanderersJournal.MOD_ID, Component.literal(Services.PLATFORM.modName(WanderersJournal.MOD_ID)), PackSource.BUILT_IN, Optional.empty());
        List<PackResources> packs = Services.PLATFORM.modPacks(WanderersJournal.MOD_ID, location);
        try (MultiPackResourceManager manager = new MultiPackResourceManager(PackType.SERVER_DATA, packs)) {
            return read(manager);
        }
    }

    @Override
    protected void apply(MapRules rules, ResourceManager manager, ProfilerFiller profiler) {
        MapRules.set(rules);
    }

    private static <T> List<T> load(ResourceManager manager, FileToIdConverter converter, Codec<List<T>> codec) {
        List<T> rules = new ArrayList<>();
        DataFiles.load(manager, converter, "map rule", codec, (id, parsed) -> rules.addAll(parsed));
        return rules;
    }
}
