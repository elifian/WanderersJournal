package dev.elifian.journal.common.rumor;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.data.DataFiles;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class RumorFiles extends SimplePreparableReloadListener<Map<ResourceLocation, RumorEntry>> {

    public static final ResourceLocation VANILLA_PACK = WanderersJournal.id("vanilla_rumors");
    public static final String VANILLA_PACK_PATH = "resourcepacks/" + VANILLA_PACK.getPath();
    public static final Component VANILLA_PACK_TITLE = Component.translatable(VANILLA_PACK.toLanguageKey("pack"));
    private static final FileToIdConverter FILES = FileToIdConverter.json("wanderers_journal/rumors");

    // Snapshot publication: see ServerSettings.
    private static volatile Map<ResourceLocation, RumorEntry> current = Map.of();

    public static Map<ResourceLocation, RumorEntry> current() {
        return current;
    }

    @Override
    protected Map<ResourceLocation, RumorEntry> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, RumorEntry> rumors = new LinkedHashMap<>();
        DataFiles.load(manager, FILES, "rumour", RumorEntry.CODEC, DataFiles::writeId, rumors::put);
        return rumors;
    }

    @Override
    protected void apply(Map<ResourceLocation, RumorEntry> rumors, ResourceManager manager, ProfilerFiller profiler) {
        current = Map.copyOf(rumors);
    }
}
