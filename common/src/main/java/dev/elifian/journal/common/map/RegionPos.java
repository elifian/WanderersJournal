package dev.elifian.journal.common.map;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record RegionPos(int x, int z) {

    public static final int SHIFT = 5;
    public static final int ROW = 1 << SHIFT;
    public static final int MASK = ROW - 1;
    public static final int CHUNKS = ROW * ROW;
    public static final int WORDS = CHUNKS / Long.SIZE;
    public static final StreamCodec<ByteBuf, RegionPos> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, RegionPos::x, ByteBufCodecs.VAR_INT, RegionPos::z, RegionPos::new);

    public static RegionPos ofChunk(int chunkX, int chunkZ) {
        return new RegionPos(chunkX >> SHIFT, chunkZ >> SHIFT);
    }

    public static int index(int chunkX, int chunkZ) {
        return (chunkZ & MASK) << SHIFT | (chunkX & MASK);
    }

    public static int chunkX(int regionX, int index) {
        return regionX << SHIFT | index & MASK;
    }

    public static int chunkZ(int regionZ, int index) {
        return regionZ << SHIFT | index >> SHIFT;
    }

    public static boolean has(long[] bits, int index) {
        return (bits[index >> 6] >>> (index & 63) & 1L) != 0L;
    }

    public static void set(long[] bits, int index) {
        bits[index >> 6] |= 1L << (index & 63);
    }

    public static void clear(long[] bits, int index) {
        bits[index >> 6] &= ~(1L << (index & 63));
    }
}
