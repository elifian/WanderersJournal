package dev.elifian.journal.common.map;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public record ServerMapSettings(KnowledgeMode knowledge, boolean mergeOnJoin, boolean requireJournal, int scanRadius, int chunksPerTick, int scanIntervalTicks, int rescanMinutes, int hillRelief, int peakRelief, int regionsPerTick, int saveIntervalTicks, Set<ResourceLocation> ignoredDimensions) {

    // Snapshot publication: see ServerSettings.
    private static volatile ServerMapSettings current;

    public static ServerMapSettings current() {
        return current;
    }

    public static void set(ServerMapSettings settings) {
        current = settings;
    }
}
