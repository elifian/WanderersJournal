package dev.elifian.journal.common.client.map;

import com.google.gson.JsonElement;
import dev.elifian.journal.common.client.WorldJsonStore;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class MapZoomStore {

    private static final String MINIMAP = "minimap|";
    private static final WorldJsonStore STORE = new WorldJsonStore("wanderers_journal_zoom.json", "the journal map zoom");

    private MapZoomStore() {
    }

    public static double scale(ResourceKey<Level> dimension) {
        return stored("", dimension);
    }

    public static double minimapScale(ResourceKey<Level> dimension) {
        return stored(MINIMAP, dimension);
    }

    static void save(ResourceKey<Level> dimension, double scale) {
        write(key("", WorldJsonStore.world(), dimension), scale);
    }

    public static void saveMinimap(ResourceKey<Level> dimension, double scale) {
        write(key(MINIMAP, WorldJsonStore.world(), dimension), scale);
    }

    private static double stored(String prefix, ResourceKey<Level> dimension) {
        JsonElement saved = STORE.stored(world -> key(prefix, world, dimension));
        return saved != null ? saved.getAsDouble() : MapSettings.defaultScale;
    }

    private static void write(String key, double scale) {
        STORE.entries().addProperty(key, scale);
        STORE.save();
    }

    private static String key(String prefix, String world, ResourceKey<Level> dimension) {
        return prefix + world + "|" + dimension.location();
    }
}
