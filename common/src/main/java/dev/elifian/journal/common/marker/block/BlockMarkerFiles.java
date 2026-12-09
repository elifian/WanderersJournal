package dev.elifian.journal.common.marker.block;

import dev.elifian.journal.common.data.DataFiles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class BlockMarkerFiles extends SimplePreparableReloadListener<List<BlockMarkers.Rule>> {

    private static final FileToIdConverter FILES = FileToIdConverter.json("wanderers_journal/block_markers");

    @Override
    protected List<BlockMarkers.Rule> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<BlockMarkers.Rule> rules = new ArrayList<>();
        DataFiles.load(manager, FILES, "block marker", BlockMarkerFile.CODEC,
                (id, rule) -> rules.add(new BlockMarkers.Rule(id, rule.blocks(), rule)));
        return rules;
    }

    @Override
    protected void apply(List<BlockMarkers.Rule> rules, ResourceManager manager, ProfilerFiller profiler) {
        BlockMarkers.loaded(rules);
    }
}
