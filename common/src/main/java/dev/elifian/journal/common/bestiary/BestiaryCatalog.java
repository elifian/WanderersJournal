package dev.elifian.journal.common.bestiary;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.BestiaryEntry;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class BestiaryCatalog {

    public static final ResourceLocation OTHER_CHAPTER = WanderersJournal.id("bestiary_other");
    // Immutable map rebuilt and swapped whole by BestiaryService on server start and stop; readers take one reference.
    private static volatile Map<ResourceLocation, BestiaryEntry> entries = Map.of();

    private BestiaryCatalog() {
    }

    public static Map<ResourceLocation, BestiaryEntry> entries() {
        return entries;
    }

    public static @Nullable BestiaryEntry entry(ResourceLocation entity) {
        return entries.get(entity);
    }

    static void set(Map<ResourceLocation, BestiaryEntry> value) {
        entries = value;
    }
}
