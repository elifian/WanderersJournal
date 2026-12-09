package dev.elifian.journal.common.scrap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.Arrays;
import java.util.BitSet;
import java.util.function.Function;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record TornPatch(ResourceKey<Level> dimension, int chunkX, int chunkZ, int columns, int rows, BitSet cells) {

    public static final int MAX_SIDE = ScrapArea.MAX_SIDE / 16 + 1;
    private static final int MAX_CHUNK = Level.MAX_LEVEL_SIZE >> 4;
    private static final int MAX_CELL_BYTES = (MAX_SIDE * MAX_SIDE + Byte.SIZE - 1) / Byte.SIZE;
    private static final Codec<BitSet> CELLS_CODEC = Codec.LONG_STREAM.xmap(longs -> BitSet.valueOf(longs.toArray()),
            cells -> Arrays.stream(cells.toLongArray()));

    public static final Codec<TornPatch> CODEC = RecordCodecBuilder.<TornPatch>create(instance -> instance.group(
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(TornPatch::dimension),
            Codec.intRange(-MAX_CHUNK, MAX_CHUNK).fieldOf("chunkX").forGetter(TornPatch::chunkX),
            Codec.intRange(-MAX_CHUNK, MAX_CHUNK).fieldOf("chunkZ").forGetter(TornPatch::chunkZ),
            Codec.intRange(1, MAX_SIDE).fieldOf("columns").forGetter(TornPatch::columns),
            Codec.intRange(1, MAX_SIDE).fieldOf("rows").forGetter(TornPatch::rows),
            CELLS_CODEC.fieldOf("cells").forGetter(TornPatch::cells)
    ).apply(instance, TornPatch::new)).validate(patch -> patch.valid() ? DataResult.success(patch) : DataResult.error(() -> "Torn patch with cells past its " + patch.columns + " by " + patch.rows + " chunks"));

    public static final StreamCodec<ByteBuf, TornPatch> STREAM_CODEC = StreamCodec.composite(
            DimensionCodec.STREAM_CODEC, TornPatch::dimension,
            ByteBufCodecs.VAR_INT, TornPatch::chunkX,
            ByteBufCodecs.VAR_INT, TornPatch::chunkZ,
            ByteBufCodecs.VAR_INT, TornPatch::columns,
            ByteBufCodecs.VAR_INT, TornPatch::rows,
            ByteBufCodecs.byteArray(MAX_CELL_BYTES).map(BitSet::valueOf, BitSet::toByteArray), TornPatch::cells,
            TornPatch::new).map(TornPatch::checked, Function.identity());

    public static TornPatch of(ScrapArea area, Known known) {
        int columns = area.maxChunkX() - area.minChunkX() + 1;
        int rows = area.maxChunkZ() - area.minChunkZ() + 1;
        BitSet cells = new BitSet(columns * rows);
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (known.at(area.minChunkX() + column, area.minChunkZ() + row)) cells.set(row * columns + column);
            }
        }
        return new TornPatch(area.dimension(), area.minChunkX(), area.minChunkZ(), columns, rows, cells);
    }

    public interface Known {

        boolean at(int chunkX, int chunkZ);
    }

    public int heal(ScrapArea area) {
        if (!area.dimension().equals(dimension)) return 0;
        int healed = 0;
        for (int z = Math.max(chunkZ, area.minChunkZ()); z <= Math.min(chunkZ + rows - 1, area.maxChunkZ()); z++) {
            for (int x = Math.max(chunkX, area.minChunkX()); x <= Math.min(chunkX + columns - 1, area.maxChunkX()); x++) {
                if (heal(x, z)) healed++;
            }
        }
        return healed;
    }

    private static TornPatch checked(TornPatch patch) {
        if (Math.abs(patch.chunkX) > MAX_CHUNK || Math.abs(patch.chunkZ) > MAX_CHUNK || patch.columns < 1 || patch.rows < 1 || patch.columns > MAX_SIDE || patch.rows > MAX_SIDE || !patch.valid()) {
            throw new DecoderException("Torn patch at chunk " + patch.chunkX + ", " + patch.chunkZ);
        }
        return patch;
    }

    private boolean valid() {
        return cells.length() <= columns * rows;
    }

    public boolean torn(int x, int z) {
        return x >= chunkX && x < chunkX + columns && z >= chunkZ && z < chunkZ + rows && cells.get((z - chunkZ) * columns + x - chunkX);
    }

    public boolean overlaps(ScrapArea area) {
        if (!area.dimension().equals(dimension)) return false;
        int minX = Math.max(chunkX, area.minChunkX());
        int maxX = Math.min(chunkX + columns - 1, area.maxChunkX());
        for (int z = Math.max(chunkZ, area.minChunkZ()); z <= Math.min(chunkZ + rows - 1, area.maxChunkZ()); z++) {
            int row = (z - chunkZ) * columns - chunkX;
            int next = cells.nextSetBit(row + minX);
            if (next >= 0 && next <= row + maxX) return true;
        }
        return false;
    }

    public boolean heal(int x, int z) {
        if (!torn(x, z)) return false;
        cells.clear((z - chunkZ) * columns + x - chunkX);
        return true;
    }

    public boolean healed() {
        return cells.isEmpty();
    }

    public TornPatch copy() {
        return new TornPatch(dimension, chunkX, chunkZ, columns, rows, (BitSet) cells.clone());
    }
}
