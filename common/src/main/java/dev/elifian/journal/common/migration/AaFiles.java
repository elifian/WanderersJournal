package dev.elifian.journal.common.migration;

import dev.elifian.journal.common.WanderersJournal;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

final class AaFiles {

    static final String GLOBAL_MARKERS = "aAtlasGlobalMarkers.dat";
    static final String GLOBAL_TILES = "aAtlasTiles.dat";
    private static final Pattern ATLAS = Pattern.compile("aAtlas_(\\d+)\\.dat");

    record DimensionFile(ResourceKey<Level> dimension, Path path) {
    }

    private AaFiles() {
    }

    static List<DimensionFile> find(MinecraftServer server, String name) {
        Path root = server.getWorldPath(LevelResource.ROOT);
        List<DimensionFile> files = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            Path path = DimensionType.getStorageFolder(level.dimension(), root).resolve("data").resolve(name);
            if (Files.isRegularFile(path)) files.add(new DimensionFile(level.dimension(), path));
        }
        return files;
    }

    static List<DimensionFile> atlas(MinecraftServer server, int atlasId) {
        return find(server, "aAtlas_" + atlasId + ".dat");
    }

    static List<DimensionFile> markers(MinecraftServer server, int atlasId) {
        return find(server, "aaMarkers_" + atlasId + ".dat");
    }

    static TreeSet<Integer> atlasIds(MinecraftServer server) {
        Path root = server.getWorldPath(LevelResource.ROOT);
        TreeSet<Integer> ids = new TreeSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            Path directory = DimensionType.getStorageFolder(level.dimension(), root).resolve("data");
            if (!Files.isDirectory(directory)) continue;
            try (Stream<Path> files = Files.list(directory)) {
                files.forEach(file -> {
                    Matcher matcher = ATLAS.matcher(file.getFileName().toString());
                    if (matcher.matches()) ids.add(Integer.parseInt(matcher.group(1)));
                });
            } catch (IOException exception) {
                WanderersJournal.LOGGER.error("Failed to list {}", directory, exception);
            }
        }
        return ids;
    }

    static @Nullable CompoundTag read(Path path) {
        try {
            return NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap()).getCompound("data");
        } catch (IOException exception) {
            WanderersJournal.LOGGER.error("Failed to read Antique Atlas file {}", path, exception);
            return null;
        }
    }
}
