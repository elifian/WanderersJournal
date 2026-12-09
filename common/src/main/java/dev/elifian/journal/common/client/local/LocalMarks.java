package dev.elifian.journal.common.client.local;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.gui.JournalToast;
import dev.elifian.journal.common.map.MapFiles;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerInk;
import dev.elifian.journal.common.marker.MarkerRules;
import dev.elifian.journal.common.marker.MarkerSettings;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.network.ClientPayloads;
import dev.elifian.journal.common.network.c2s.MarkerRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.PinMarkerC2SPacket;
import dev.elifian.journal.common.network.c2s.StrokeRequestC2SPacket;
import dev.elifian.journal.common.network.s2c.MarkerSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.PinSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.StrokeSyncS2CPacket;
import dev.elifian.journal.common.notice.JournalNotice;
import dev.elifian.journal.common.stroke.Stroke;
import dev.elifian.journal.common.stroke.StrokeSettings;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;

final class LocalMarks {

    private static final String MARKERS = "markers";
    private static final String PINS = "pins";
    private static final String STROKES = "strokes";
    private static final Codec<List<Marker>> MARKER_CODEC = Marker.CODEC.listOf();
    private static final Codec<List<UUID>> PIN_CODEC = UUIDUtil.CODEC.listOf();
    private static final Codec<List<Stroke>> STROKE_CODEC = Stroke.CODEC.listOf();

    private final MapFiles files;
    private final Path path;
    private final Map<UUID, Marker> markers = new LinkedHashMap<>();
    private final Set<UUID> pins = new LinkedHashSet<>();
    private final Map<UUID, Stroke> strokes = new LinkedHashMap<>();
    private boolean dirty;

    private LocalMarks(MapFiles files, Path path) {
        this.files = files;
        this.path = path;
    }

    static LocalMarks read(MapFiles files, Path path) {
        LocalMarks marks = new LocalMarks(files, path);
        CompoundTag tag = files.read(path, (in, version) -> NbtIo.read(in));
        if (tag == null) return marks;
        load(tag, MARKERS, MARKER_CODEC, marker -> marks.markers.put(marker.id(), marker));
        load(tag, PINS, PIN_CODEC, marks.pins::add);
        load(tag, STROKES, STROKE_CODEC, stroke -> marks.strokes.put(stroke.id(), stroke));
        return marks;
    }

    void publish() {
        ClientPayloads.accept(new MarkerSyncS2CPacket(true, Visibility.PRIVATE, MarkerInk.NONE, List.copyOf(markers.values()), List.of()));
        ClientPayloads.accept(new PinSyncS2CPacket(List.copyOf(pins)));
        ClientPayloads.accept(new StrokeSyncS2CPacket(true, true, List.copyOf(strokes.values()), List.of()));
    }

    void marker(MarkerRequestC2SPacket request) {
        Marker existing = markers.get(request.marker().id());
        Marker stored = request.marker().sanitized(existing, author());
        if (stored == null) return;
        if (request.delete()) {
            if (existing == null) return;
            markers.remove(existing.id());
            syncMarkers(List.of(), List.of(existing.id()));
            if (pins.remove(existing.id())) syncPins();
            return;
        }
        Component refusal = existing == null ? MarkerSettings.current().refusal(markers.size()) : null;
        if (refusal != null) {
            JournalToast.notice(JournalNotice.Kind.MARKERS, refusal);
            return;
        }
        markers.put(stored.id(), stored);
        syncMarkers(List.of(stored), List.of());
    }

    void pin(PinMarkerC2SPacket request) {
        UUID marker = request.marker();
        if (!request.pinned()) {
            if (pins.remove(marker)) syncPins();
            return;
        }
        if (!markers.containsKey(marker)) return;
        if (MarkerRules.pinLimitReached(pins, marker)) {
            JournalToast.notice(JournalNotice.Kind.MARKERS, MarkerRules.pinLimitText());
            return;
        }
        if (pins.add(marker)) syncPins();
    }

    void stroke(StrokeRequestC2SPacket request) {
        Stroke requested = request.stroke();
        Stroke existing = strokes.get(requested.id());
        if (request.delete()) {
            if (existing == null) return;
            strokes.remove(existing.id());
            syncStrokes(List.of(), List.of(existing.id()));
            return;
        }
        Stroke stored = existing != null ? requested.restyled(existing) : requested.accepted(author());
        if (stored == null) return;
        Component refusal = existing == null ? StrokeSettings.current().refusal(strokes.size(), stored) : null;
        if (refusal != null) {
            JournalToast.notice(JournalNotice.Kind.LINES, refusal);
            return;
        }
        strokes.put(stored.id(), stored);
        syncStrokes(List.of(stored), List.of());
    }

    void save() {
        if (!dirty) return;
        dirty = false;
        CompoundTag tag = new CompoundTag();
        tag.put(MARKERS, MARKER_CODEC.encodeStart(NbtOps.INSTANCE, List.copyOf(markers.values())).getOrThrow());
        tag.put(PINS, PIN_CODEC.encodeStart(NbtOps.INSTANCE, List.copyOf(pins)).getOrThrow());
        tag.put(STROKES, STROKE_CODEC.encodeStart(NbtOps.INSTANCE, List.copyOf(strokes.values())).getOrThrow());
        files.write(path, out -> NbtIo.write(tag, out));
    }

    private void syncMarkers(List<Marker> upserts, List<UUID> removed) {
        dirty = true;
        ClientPayloads.accept(new MarkerSyncS2CPacket(false, Visibility.PRIVATE, MarkerInk.NONE, upserts, removed));
    }

    private void syncPins() {
        dirty = true;
        ClientPayloads.accept(new PinSyncS2CPacket(List.copyOf(pins)));
    }

    private void syncStrokes(List<Stroke> upserts, List<UUID> removed) {
        dirty = true;
        ClientPayloads.accept(new StrokeSyncS2CPacket(false, true, upserts, removed));
    }

    private static UUID author() {
        return Minecraft.getInstance().player.getUUID();
    }

    private static <T> void load(CompoundTag tag, String key, Codec<List<T>> codec, Consumer<T> sink) {
        if (!tag.contains(key)) return;
        codec.parse(NbtOps.INSTANCE, tag.get(key)).resultOrPartial(error -> WanderersJournal.LOGGER.warn("Skipping local {}: {}", key, error)).ifPresent(values -> values.forEach(sink));
    }
}
