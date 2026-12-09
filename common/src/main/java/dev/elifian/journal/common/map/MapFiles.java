package dev.elifian.journal.common.map;

import dev.elifian.journal.common.WanderersJournal;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

public final class MapFiles {

    private static final int VERSION = 2;
    // Longest wait for queued writes to reach disk before the game exits.
    private static final Duration SHUTDOWN_WAIT = Duration.ofMinutes(1);

    private final Path root;
    // Single IO thread: writes to one file never overlap and keep submission order.
    private final ExecutorService writer = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "wanderers-journal-map-io");
        thread.setDaemon(true);
        return thread;
    });
    // Latest queued write per file; reads await it so they never see a stale file.
    private final Map<Path, CompletableFuture<Void>> pending = new ConcurrentHashMap<>();

    public MapFiles(Path root) {
        this.root = root;
    }

    public static Path worldRoot(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(WanderersJournal.MOD_ID);
    }

    public interface Body {

        void write(DataOutputStream out) throws IOException;
    }

    public interface Reader<T> {

        T read(DataInputStream in, int version) throws IOException;
    }

    public interface IoWriter {

        void write(Path file) throws IOException;
    }

    public Path palette(ResourceKey<Level> dimension) {
        return dimensionDirectory(root, dimension).resolve("palette.dat");
    }

    public Path tiles(ResourceKey<Level> dimension, int regionX, int regionZ) {
        return dimensionDirectory(root, dimension).resolve(regionFile(regionX, regionZ));
    }

    Path knowledge(String owner, ResourceKey<Level> dimension, int regionX, int regionZ) {
        return dimensionDirectory(ownerDirectory(owner), dimension).resolve(regionFile(regionX, regionZ));
    }

    Path members() {
        return root.resolve("members.dat");
    }

    Path ownerDirectory(String owner) {
        return root.resolve("knowledge").resolve(folderName(owner));
    }

    public void write(Path path, Body body) {
        CompletableFuture<Void> write = CompletableFuture.runAsync(() -> store(path, body), writer);
        pending.put(path, write);
        write.whenComplete((ignored, error) -> pending.remove(path, write));
    }

    private static void store(Path path, Body body) {
        try {
            writeAtomically(path, temporary -> writeVersioned(temporary, body));
        } catch (IOException | RuntimeException exception) {
            WanderersJournal.LOGGER.error("Failed to write map file {}", path, exception);
        }
    }

    private static void writeVersioned(Path file, Body body) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(file))))) {
            out.writeByte(VERSION);
            body.write(out);
        }
    }

    public static void writeAtomically(Path path, IoWriter writer) throws IOException {
        Files.createDirectories(path.getParent());
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        writer.write(temporary);
        Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    public <T> @Nullable T read(Path path, Reader<T> reader) {
        await(pending.get(path));
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(path))))) {
            int version = in.readByte();
            if (version < 1 || version > VERSION) throw new IOException("Unsupported map file version");
            return reader.read(in, version);
        } catch (NoSuchFileException exception) {
            return null;
        } catch (IOException exception) {
            WanderersJournal.LOGGER.error("Failed to read map file {}", path, exception);
            return null;
        }
    }

    public List<Path> regionFiles(Path directory) {
        for (Map.Entry<Path, CompletableFuture<Void>> write : pending.entrySet()) {
            if (write.getKey().startsWith(directory)) await(write.getValue());
        }
        if (!Files.isDirectory(directory)) return List.of();
        try (Stream<Path> walk = Files.walk(directory)) {
            List<Path> files = new ArrayList<>();
            walk.filter(path -> path.getFileName().toString().startsWith("r.") && path.getFileName().toString().endsWith(".dat")).forEach(files::add);
            return files;
        } catch (IOException exception) {
            WanderersJournal.LOGGER.error("Failed to list map files in {}", directory, exception);
            return List.of();
        }
    }

    public ResourceKey<Level> dimensionOf(Path ownerDirectory, Path file) {
        Path relative = ownerDirectory.relativize(file.getParent());
        String namespace = relative.getName(0).toString();
        StringBuilder path = new StringBuilder();
        for (int i = 1; i < relative.getNameCount(); i++) {
            if (i > 1) path.append('/');
            path.append(relative.getName(i));
        }
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(namespace, path.toString()));
    }

    public @Nullable RegionPos regionOf(Path file) {
        String[] parts = file.getFileName().toString().split("\\.");
        if (parts.length != 4) return null;
        try {
            return new RegionPos(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public void close(Duration wait) {
        writer.shutdown();
        if (awaitTermination(wait)) return;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> awaitTermination(SHUTDOWN_WAIT), "wanderers-journal-map-flush"));
    }

    public void awaitClosed() {
        awaitTermination(SHUTDOWN_WAIT);
    }

    private boolean awaitTermination(Duration wait) {
        try {
            return writer.awaitTermination(wait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static void await(@Nullable CompletableFuture<Void> write) {
        if (write == null) return;
        try {
            write.join();
        } catch (CompletionException exception) {
            WanderersJournal.LOGGER.error("Map writer failed", exception);
        }
    }

    private static Path dimensionDirectory(Path base, ResourceKey<Level> dimension) {
        return base.resolve(dimension.location().getNamespace()).resolve(dimension.location().getPath());
    }

    private static String regionFile(int regionX, int regionZ) {
        return "r." + regionX + "." + regionZ + ".dat";
    }

    public static String folderName(String owner) {
        StringBuilder name = new StringBuilder();
        for (byte value : owner.getBytes(StandardCharsets.UTF_8)) {
            char character = (char) (value & 0xFF);
            boolean safe = character >= 'a' && character <= 'z' || character >= 'A' && character <= 'Z' || character >= '0' && character <= '9' || character == '-' || character == '_';
            if (safe) name.append(character);
            else name.append('%').append(String.format("%02X", value & 0xFF));
        }
        return name.toString();
    }
}
