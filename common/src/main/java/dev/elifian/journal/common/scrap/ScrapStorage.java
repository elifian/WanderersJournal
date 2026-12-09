package dev.elifian.journal.common.scrap;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.map.MapFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

final class ScrapStorage {

    private static final String SNAPSHOT = "snapshot";
    private static final int CACHED = 64;
    private static final Map<UUID, ScrapSnapshot> CACHE = new LinkedHashMap<>(CACHED, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, ScrapSnapshot> eldest) {
            return size() > CACHED;
        }
    };

    private ScrapStorage() {
    }

    static boolean put(MinecraftServer server, UUID id, ScrapSnapshot snapshot) {
        Path path = path(server, id);
        try {
            CompoundTag tag = new CompoundTag();
            tag.put(SNAPSHOT, ScrapSnapshot.CODEC.encodeStart(NbtOps.INSTANCE, snapshot).getOrThrow());
            MapFiles.writeAtomically(path, temporary -> NbtIo.writeCompressed(tag, temporary));
        } catch (IOException exception) {
            WanderersJournal.LOGGER.error("Failed to write map scrap {}", path, exception);
            return false;
        }
        CACHE.put(id, snapshot);
        return true;
    }

    static @Nullable ScrapSnapshot get(MinecraftServer server, UUID id) {
        ScrapSnapshot cached = CACHE.get(id);
        if (cached != null) return cached;
        Path path = path(server, id);
        if (!Files.isRegularFile(path)) return null;
        try {
            CompoundTag tag = NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap());
            ScrapSnapshot snapshot = ScrapSnapshot.CODEC.parse(NbtOps.INSTANCE, tag.getCompound(SNAPSHOT)).resultOrPartial(WanderersJournal.LOGGER::error).orElse(null);
            if (snapshot != null) CACHE.put(id, snapshot);
            return snapshot;
        } catch (IOException exception) {
            WanderersJournal.LOGGER.error("Failed to read map scrap {}", path, exception);
            return null;
        }
    }

    static void clear() {
        CACHE.clear();
    }

    private static Path path(MinecraftServer server, UUID id) {
        return MapFiles.worldRoot(server).resolve("scraps").resolve(id + ".dat");
    }
}
