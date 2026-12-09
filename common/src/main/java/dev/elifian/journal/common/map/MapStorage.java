package dev.elifian.journal.common.map;

import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

final class MapStorage {

    private static final long EVICT_IDLE_TICKS = 6000L;
    private static final Duration CLOSE_WAIT = Duration.ofMinutes(1);

    private final MapFiles files;
    private final Knowledge knowledge;
    private final MemberLog members;
    private final Map<ResourceKey<Level>, DimensionMap> dimensions = new HashMap<>();
    private long clock;
    private long nextSave;

    MapStorage(Path root) {
        files = new MapFiles(root);
        knowledge = new Knowledge(files);
        members = new MemberLog(files);
    }

    DimensionMap dimension(ResourceKey<Level> dimension) {
        DimensionMap map = dimensions.get(dimension);
        if (map == null) {
            map = new DimensionMap(dimension, files);
            map.tick(clock);
            dimensions.put(dimension, map);
        }
        return map;
    }

    Knowledge knowledge() {
        return knowledge;
    }

    MemberLog members() {
        return members;
    }

    void tick(long clock) {
        this.clock = clock;
        knowledge.tick(clock);
        for (DimensionMap map : dimensions.values()) map.tick(clock);
        if (clock < nextSave) return;
        nextSave = clock + ServerMapSettings.current().saveIntervalTicks();
        save();
        knowledge.evict(EVICT_IDLE_TICKS);
        for (DimensionMap map : dimensions.values()) map.evict(EVICT_IDLE_TICKS);
    }

    void save() {
        for (DimensionMap map : dimensions.values()) map.save();
        knowledge.save();
        members.save();
    }

    void close() {
        save();
        files.close(CLOSE_WAIT);
    }
}
