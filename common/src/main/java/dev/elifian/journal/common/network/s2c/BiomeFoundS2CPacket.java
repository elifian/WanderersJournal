package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.network.c2s.BiomeSearchC2SPacket;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BiomeFoundS2CPacket(int search, LongList chunks, boolean done) implements CustomPacketPayload {

    public static final int MAX_CHUNKS = 4096;

    private static final StreamCodec<ByteBuf, LongList> CHUNKS = StreamCodec.of(BiomeFoundS2CPacket::writeChunks, BiomeFoundS2CPacket::readChunks);

    public static final Type<BiomeFoundS2CPacket> TYPE = new Type<>(WanderersJournal.id("biome_found"));
    public static final StreamCodec<ByteBuf, BiomeFoundS2CPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, BiomeFoundS2CPacket::search, CHUNKS, BiomeFoundS2CPacket::chunks, ByteBufCodecs.BOOL, BiomeFoundS2CPacket::done, BiomeFoundS2CPacket::new);

    @Override
    public Type<BiomeFoundS2CPacket> type() {
        return TYPE;
    }

    private static void writeChunks(ByteBuf buffer, LongList chunks) {
        VarInt.write(buffer, chunks.size());
        for (int i = 0; i < chunks.size(); i++) buffer.writeLong(chunks.getLong(i));
    }

    private static LongList readChunks(ByteBuf buffer) {
        int count = VarInt.read(buffer);
        if (count > MAX_CHUNKS) throw new DecoderException("Too many chunks: " + count);
        LongArrayList chunks = new LongArrayList(count);
        for (int i = 0; i < count; i++) chunks.add(buffer.readLong());
        return chunks;
    }
}
