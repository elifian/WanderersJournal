package dev.elifian.journal.common.scrap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.stroke.Stroke;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record ScrapSnapshot(ScrapArea area, List<ResourceLocation> palette, short[] tiles, List<Stroke> strokes, List<Marker> markers) {

    public static final int MAX_PALETTE = 4096;
    public static final int MAX_STROKES = 256;
    public static final int MAX_POINTS = 32768;
    public static final int MAX_MARKERS = 256;

    private static final Codec<short[]> TILES_CODEC = Codec.INT_STREAM.xmap(ScrapSnapshot::shorts,
            tiles -> IntStream.range(0, tiles.length).map(i -> tiles[i]));

    public static final Codec<ScrapSnapshot> CODEC = RecordCodecBuilder.<ScrapSnapshot>create(instance -> instance.group(
            ScrapArea.CODEC.fieldOf("area").forGetter(ScrapSnapshot::area),
            ResourceLocation.CODEC.sizeLimitedListOf(MAX_PALETTE).fieldOf("palette").forGetter(ScrapSnapshot::palette),
            TILES_CODEC.fieldOf("tiles").forGetter(ScrapSnapshot::tiles),
            Stroke.CODEC.sizeLimitedListOf(MAX_STROKES).fieldOf("strokes").forGetter(ScrapSnapshot::strokes),
            Marker.CODEC.sizeLimitedListOf(MAX_MARKERS).fieldOf("markers").forGetter(ScrapSnapshot::markers)
    ).apply(instance, ScrapSnapshot::new)).validate(ScrapSnapshot::validate);

    public static final StreamCodec<ByteBuf, ScrapSnapshot> STREAM_CODEC = StreamCodec.of(ScrapSnapshot::write, ScrapSnapshot::read);

    private static final StreamCodec<ByteBuf, List<ResourceLocation>> PALETTE_CODEC = ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_PALETTE));
    private static final StreamCodec<ByteBuf, List<Stroke>> STROKES_CODEC = Stroke.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_STROKES));
    private static final StreamCodec<ByteBuf, List<Marker>> MARKERS_CODEC = Marker.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_MARKERS));

    public static int columns(ScrapArea area) {
        return area.maxChunkX() - area.minChunkX() + 3;
    }

    public static int rows(ScrapArea area) {
        return area.maxChunkZ() - area.minChunkZ() + 3;
    }

    public short tile(int chunkX, int chunkZ) {
        int column = chunkX - area.minChunkX() + 1;
        int row = chunkZ - area.minChunkZ() + 1;
        int columns = columns(area);
        if (column < 0 || row < 0 || column >= columns || row >= rows(area)) return 0;
        return tiles[row * columns + column];
    }

    private static DataResult<ScrapSnapshot> validate(ScrapSnapshot snapshot) {
        if (snapshot.tiles.length != columns(snapshot.area) * rows(snapshot.area)) {
            return DataResult.error(() -> "Scrap of " + snapshot.area + " has " + snapshot.tiles.length + " tiles");
        }
        for (short tile : snapshot.tiles) {
            if (tile < 0 || tile >= Math.max(1, snapshot.palette.size())) {
                return DataResult.error(() -> "Scrap of " + snapshot.area + " has tile " + tile + " past its palette");
            }
        }
        return DataResult.success(snapshot);
    }

    private static short[] shorts(IntStream values) {
        int[] ints = values.toArray();
        short[] tiles = new short[ints.length];
        for (int i = 0; i < ints.length; i++) tiles[i] = (short) ints[i];
        return tiles;
    }

    private static void write(ByteBuf buffer, ScrapSnapshot snapshot) {
        ScrapArea.STREAM_CODEC.encode(buffer, snapshot.area);
        PALETTE_CODEC.encode(buffer, snapshot.palette);
        for (short tile : snapshot.tiles) ByteBufCodecs.VAR_INT.encode(buffer, (int) tile);
        STROKES_CODEC.encode(buffer, snapshot.strokes);
        MARKERS_CODEC.encode(buffer, snapshot.markers);
    }

    private static ScrapSnapshot read(ByteBuf buffer) {
        ScrapArea area = ScrapArea.STREAM_CODEC.decode(buffer);
        List<ResourceLocation> palette = PALETTE_CODEC.decode(buffer);
        short[] tiles = new short[columns(area) * rows(area)];
        for (int i = 0; i < tiles.length; i++) {
            int tile = ByteBufCodecs.VAR_INT.decode(buffer);
            if (tile < 0 || tile >= Math.max(1, palette.size())) {
                throw new DecoderException("Scrap tile " + tile + " past a palette of " + palette.size());
            }
            tiles[i] = (short) tile;
        }
        List<Stroke> strokes = STROKES_CODEC.decode(buffer);
        if (strokes.stream().mapToInt(Stroke::points).sum() > MAX_POINTS) {
            throw new DecoderException("Scrap with more than " + MAX_POINTS + " line points");
        }
        return new ScrapSnapshot(area, palette, tiles, strokes, MARKERS_CODEC.decode(buffer));
    }
}
