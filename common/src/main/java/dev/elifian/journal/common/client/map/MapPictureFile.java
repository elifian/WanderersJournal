package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.WorldJsonStore;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

final class MapPictureFile implements Runnable {

    // Producer back-pressure: a full queue makes offer() fail, so the exporter paces itself to the encoder and holds at most this many strips in memory.
    private static final int QUEUED_STRIPS = 2;
    // Output buffer size: large enough to batch PNG writes into few syscalls.
    private static final int BUFFER_BYTES = 1 << 20;
    // Upper bound on how long awaitEnd() blocks the caller while the writer thread unwinds.
    private static final long STOP_WAIT_MILLIS = 5000L;
    private static final String PICTURE = ".png";
    private static final String UNFINISHED = ".part";

    private final BlockingQueue<Strip> strips = new ArrayBlockingQueue<>(QUEUED_STRIPS);
    private final Thread thread = new Thread(this, "Wanderer's Journal map picture");
    private final String name;
    private final int width;
    private final int height;
    // Written by the writer thread, read by the exporter on the client thread.
    private volatile boolean failed;
    private volatile boolean cancelled;

    MapPictureFile(String name, int width, int height) {
        this.name = name;
        this.width = width;
        this.height = height;
        thread.setDaemon(true);
        thread.start();
    }

    static void removeUnfinished() {
        Path folder = folder();
        if (!Files.isDirectory(folder)) return;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*" + PICTURE + UNFINISHED)) {
            for (Path file : files) Files.deleteIfExists(file);
        } catch (IOException exception) {
            WanderersJournal.LOGGER.warn("Could not remove unfinished map pictures in {}", folder, exception);
        }
    }

    boolean offer(byte[] rgba, int rows) {
        return strips.offer(new Strip(rgba, rows));
    }

    boolean failed() {
        return failed;
    }

    boolean writing() {
        return thread.isAlive();
    }

    void cancel() {
        cancelled = true;
        thread.interrupt();
    }

    void awaitEnd() {
        try {
            thread.join(STOP_WAIT_MILLIS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void run() {
        Minecraft minecraft = Minecraft.getInstance();
        Path folder = folder();
        Path file = null;
        Path part = null;
        try {
            Files.createDirectories(folder);
            file = unused(folder);
            part = file.resolveSibling(file.getFileName() + UNFINISHED);
            write(part);
            Files.move(part, file, StandardCopyOption.ATOMIC_MOVE);
            String path = folder.toAbsolutePath().toString();
//#if MC >= 26.1
            //$$ Component link = Component.literal(file.getFileName().toString()).withStyle(ChatFormatting.UNDERLINE).withStyle(style -> style.withClickEvent(new ClickEvent.OpenFile(path)));
//#else
            Component link = Component.literal(file.getFileName().toString()).withStyle(ChatFormatting.UNDERLINE).withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, path)));
//#endif
            minecraft.execute(() -> MapExport.saved(link));
        } catch (IOException | InterruptedException exception) {
            delete(part);
            if (cancelled) return;
            failed = true;
            WanderersJournal.LOGGER.warn("Could not save the map picture {}", file, exception);
            minecraft.execute(() -> MapExport.failed(WanderersJournal.text("map.export.failed", exception.getMessage())));
        }
    }

    private static Path folder() {
        return WorldJsonStore.clientRoot().resolve("maps");
    }

    private void write(Path part) throws IOException, InterruptedException {
        int rowBytes = width * PngStream.PIXEL_BYTES;
        try (PngStream png = new PngStream(new BufferedOutputStream(Files.newOutputStream(part, StandardOpenOption.CREATE_NEW), BUFFER_BYTES), width, height)) {
            for (int row = 0; row < height; ) {
                Strip strip = strips.take();
                for (int line = 0; line < strip.rows(); line++) png.row(strip.rgba(), line * rowBytes);
                row += strip.rows();
                if (Thread.interrupted()) throw new InterruptedException();
            }
            png.finish();
        }
    }

    private Path unused(Path folder) {
        Path file = folder.resolve(name + PICTURE);
        for (int copy = 1; Files.exists(file) || Files.exists(folder.resolve(file.getFileName() + UNFINISHED)); copy++) {
            file = folder.resolve(name + "_" + copy + PICTURE);
        }
        return file;
    }

    private void delete(@Nullable Path part) {
        if (part == null) return;
        try {
            Files.deleteIfExists(part);
        } catch (IOException exception) {
            WanderersJournal.LOGGER.warn("Could not remove the unfinished map picture {}", part, exception);
        }
    }

    private record Strip(byte[] rgba, int rows) {
    }
}
