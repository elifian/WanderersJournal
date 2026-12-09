package dev.elifian.journal.common.bestiary;

import dev.elifian.journal.common.data.DataFiles;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class BestiaryOverrides extends SimplePreparableReloadListener<List<BestiaryOverride>> {

    private static final FileToIdConverter FILES = FileToIdConverter.json("wanderers_journal/bestiary");

    // Snapshot publication: see ServerSettings.
    private static volatile List<BestiaryOverride> current = List.of();

    public static List<BestiaryOverride> current() {
        return current;
    }

    @Override
    protected List<BestiaryOverride> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<BestiaryOverride> overrides = new ArrayList<>();
        DataFiles.load(manager, FILES, "bestiary", BestiaryOverride.CODEC, (id, parsed) -> overrides.add(withEntity(parsed, id)));
        return overrides;
    }

    @Override
    protected void apply(List<BestiaryOverride> overrides, ResourceManager manager, ProfilerFiller profiler) {
        current = overrides;
    }

    private static BestiaryOverride withEntity(BestiaryOverride parsed, ResourceLocation fileId) {
        if (parsed.entity().isPresent()) return parsed;
        return new BestiaryOverride(Optional.of(fileId), parsed.hidden(), parsed.replace(), parsed.description(), parsed.habitat(), parsed.drops(), parsed.danger(), parsed.category());
    }
}
