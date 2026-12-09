package dev.elifian.journal.common.client.local;

import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.client.WorldJsonStore;
import dev.elifian.journal.common.config.ServerSettings;
import dev.elifian.journal.common.map.MapFiles;
import dev.elifian.journal.common.map.ServerMapSettings;
import dev.elifian.journal.common.map.rules.MapRulesListener;
import dev.elifian.journal.common.network.c2s.BiomeRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.BiomeSearchC2SPacket;
import dev.elifian.journal.common.network.c2s.MarkerRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.PinMarkerC2SPacket;
import dev.elifian.journal.common.network.c2s.RegionRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.StrokeRequestC2SPacket;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

public final class LocalJournal {

    private static final String MARKS_FILE = "marks.dat";
    private static final Duration CLOSE_WAIT = Duration.ofSeconds(2);

    private static @Nullable LocalJournal current;
    private static CompletableFuture<Void> closed = CompletableFuture.completedFuture(null);

    private final MapFiles files;
    private @Nullable Store store;
    private long ticks;
    private long nextSave;

    private LocalJournal(MapFiles files) {
        this.files = files;
    }

    private record Store(LocalMap map, LocalMarks marks) {
    }

    public static void tick(Minecraft minecraft) {
        if (!ServerJournal.local()) {
            stop();
            return;
        }
        if (current == null) current = start(minecraft);
        current.update(minecraft);
    }

    public static void stop() {
        if (current == null) return;
        current.close();
        current = null;
    }

    public static void handle(CustomPacketPayload payload) {
        Store store = current == null ? null : current.store;
        if (store == null) return;
        switch (payload) {
            case RegionRequestC2SPacket request -> store.map().send(request);
            case BiomeRequestC2SPacket request -> store.map().answer(request);
            case BiomeSearchC2SPacket search -> store.map().search(search);
            case MarkerRequestC2SPacket request -> store.marks().marker(request);
            case PinMarkerC2SPacket request -> store.marks().pin(request);
            case StrokeRequestC2SPacket request -> store.marks().stroke(request);
            default -> {
            }
        }
    }

    private static LocalJournal start(Minecraft minecraft) {
        Path root = WorldJsonStore.clientRoot().resolve("local").resolve(MapFiles.folderName(WorldJsonStore.world()));
        LocalJournal journal = new LocalJournal(new MapFiles(root));
        closed.thenApplyAsync(ignored -> new Store(LocalMap.read(journal.files, root, MapRulesListener.shipped()), LocalMarks.read(journal.files, root.resolve(MARKS_FILE))), Util.ioPool()).thenAcceptAsync(journal::install, minecraft);
        return journal;
    }

    private void install(Store loaded) {
        if (current != this) return;
        store = loaded;
        loaded.marks().publish();
    }

    private void update(Minecraft minecraft) {
        if (store == null || minecraft.level == null || minecraft.player == null) return;
        store.map().tick(minecraft.level, minecraft.player, ++ticks);
        if (ticks < nextSave) return;
        nextSave = ticks + ServerMapSettings.current().saveIntervalTicks();
        save();
    }

    private void save() {
        store.map().save();
        store.marks().save();
    }

    private void close() {
        if (store != null) save();
        files.close(CLOSE_WAIT);
        closed = CompletableFuture.runAsync(files::awaitClosed, Util.ioPool());
        ServerSettings.FILE.apply();
    }
}
