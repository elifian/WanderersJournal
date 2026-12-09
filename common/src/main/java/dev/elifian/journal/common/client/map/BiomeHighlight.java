package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.network.c2s.BiomeSearchC2SPacket;
import dev.elifian.journal.common.network.s2c.BiomeFoundS2CPacket;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.OptionalLong;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class BiomeHighlight {

    private static final int SHADE = 0x60B8432F;

    private static final LongOpenHashSet CHUNKS = new LongOpenHashSet();
    private static int search;
    private static @Nullable ResourceKey<Level> dimension;
    private static @Nullable Component subject;
    private static boolean done;
    private static boolean focused;

    private BiomeHighlight() {
    }

    public static void show(ResourceKey<Level> where, List<ResourceLocation> biomes, Component name) {
        clear();
        dimension = where;
        subject = name;
        send(biomes.subList(0, Math.min(biomes.size(), BiomeSearchC2SPacket.MAX_BIOMES)));
    }

    public static void clear() {
        if (dimension == null) return;
        send(List.of());
        CHUNKS.clear();
        dimension = null;
        subject = null;
        done = false;
        focused = false;
    }

    public static void accept(BiomeFoundS2CPacket found) {
        if (found.search() != search || dimension == null) return;
        CHUNKS.addAll(found.chunks());
        done = found.done();
    }

    public static @Nullable Component status() {
        if (subject == null) return null;
        if (!done) return WanderersJournal.text("map.biomes.searching", subject);
        return WanderersJournal.text(CHUNKS.isEmpty() ? "map.biomes.none" : "map.biomes.found", subject);
    }

    public static OptionalLong takeFocus(ResourceKey<Level> shown, double blockX, double blockZ) {
        if (focused || CHUNKS.isEmpty() || !shown.equals(dimension)) return OptionalLong.empty();
        focused = true;
        long nearest = 0L;
        double best = Double.MAX_VALUE;
        for (LongIterator chunks = CHUNKS.iterator(); chunks.hasNext(); ) {
            long chunk = chunks.nextLong();
            double distance = MapRenderer.chunkCentreDistanceSqr(chunk, blockX, blockZ);
            if (distance < best) {
                best = distance;
                nearest = chunk;
            }
        }
        return OptionalLong.of(nearest);
    }

    static void render(GuiGraphics graphics, MapProjection view) {
        if (CHUNKS.isEmpty() || !view.dimension().equals(dimension)) return;
        double size = MapRenderer.CHUNK_BLOCKS * view.scale();
        int right = view.left() + view.width();
        int bottom = view.top() + view.height();
        for (LongIterator chunks = CHUNKS.iterator(); chunks.hasNext(); ) {
            long chunk = chunks.nextLong();
            double x = view.screenXNearest(ChunkPos.getX(chunk) * MapRenderer.CHUNK_BLOCKS);
            double y = view.screenYNearest(ChunkPos.getZ(chunk) * MapRenderer.CHUNK_BLOCKS);
            if (x + size < view.left() || y + size < view.top() || x > right || y > bottom) continue;
            int x0 = Mth.floor(x);
            int y0 = Mth.floor(y);
            graphics.fill(x0, y0, Math.max(x0 + 1, Mth.floor(x + size)), Math.max(y0 + 1, Mth.floor(y + size)), SHADE);
        }
    }

    private static void send(List<ResourceLocation> biomes) {
        if (dimension != null) ServerJournal.send(new BiomeSearchC2SPacket(++search, dimension, biomes));
    }
}
