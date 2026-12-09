package dev.elifian.journal.common.config;

import dev.elifian.journal.common.WanderersJournal;
import java.io.IOException;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.jetbrains.annotations.Nullable;

/** One daemon thread per mod watching its config directory. A file fires once after 200 ms without new events; the listener only hands work to the file's owner thread. */
final class ConfigWatcher {
    private static final long QUIET_NANOS = TimeUnit.MILLISECONDS.toNanos(200);
    private static final Map<String, Runnable> LISTENERS = new ConcurrentHashMap<>();
    private static @Nullable WatchService service;

    private ConfigWatcher() {
    }

    static synchronized void watch(Path file, Runnable changed) {
        LISTENERS.put(file.getFileName().toString(), changed);
        if (service != null) return;
        Path directory = file.getParent();
        WatchService started;
        try {
            Files.createDirectories(directory);
            started = FileSystems.getDefault().newWatchService();
            directory.register(started, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY);
        } catch (IOException exception) {
            WanderersJournal.LOGGER.warn("Cannot watch {}, config edits apply after a restart", directory, exception);
            return;
        }
        service = started;
        Thread thread = new Thread(() -> run(started, directory), "Wanderer's Journal config watcher");
        thread.setDaemon(true);
        thread.start();
    }

    /** Closing the service when the last file leaves ends the thread; the next {@link #watch} starts a new one. */
    static synchronized void unwatch(Path file) {
        LISTENERS.remove(file.getFileName().toString());
        if (!LISTENERS.isEmpty() || service == null) return;
        try {
            service.close();
        } catch (IOException exception) {
            WanderersJournal.LOGGER.warn("Cannot stop watching the config directory", exception);
        }
        service = null;
    }

    private static void run(WatchService watched, Path directory) {
        Map<String, Long> pending = new HashMap<>();
        try {
            while (true) {
                WatchKey key = pending.isEmpty() ? watched.take() : watched.poll(wait(pending), TimeUnit.NANOSECONDS);
                if (key != null) {
                    collect(key, pending);
                    if (!key.reset()) {
                        WanderersJournal.LOGGER.warn("{} is gone, config edits apply after a restart", directory);
                        return;
                    }
                }
                fireDue(pending);
            }
        } catch (InterruptedException | ClosedWatchServiceException exception) {
            // unwatch closed the service
        }
    }

    private static void collect(WatchKey key, Map<String, Long> pending) {
        long deadline = System.nanoTime() + QUIET_NANOS;
        for (WatchEvent<?> event : key.pollEvents()) {
            if (event.kind() == StandardWatchEventKinds.OVERFLOW) {
                for (String name : LISTENERS.keySet()) pending.put(name, deadline);
                continue;
            }
            String name = event.context().toString();
            if (LISTENERS.containsKey(name)) pending.put(name, deadline);
        }
    }

    private static long wait(Map<String, Long> pending) {
        long now = System.nanoTime();
        long nearest = Long.MAX_VALUE;
        for (long deadline : pending.values()) nearest = Math.min(nearest, deadline - now);
        return Math.max(0, nearest);
    }

    private static void fireDue(Map<String, Long> pending) {
        long now = System.nanoTime();
        Iterator<Map.Entry<String, Long>> entries = pending.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<String, Long> entry = entries.next();
            if (entry.getValue() - now > 0) continue;
            entries.remove();
            Runnable listener = LISTENERS.get(entry.getKey());
            if (listener != null) listener.run();
        }
    }
}
