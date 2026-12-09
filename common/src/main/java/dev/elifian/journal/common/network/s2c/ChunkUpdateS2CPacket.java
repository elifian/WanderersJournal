package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record ChunkUpdateS2CPacket(ResourceKey<Level> dimension, List<Entry> entries) implements CustomPacketPayload {

    public static final int MAX_ENTRIES = 256;
    public static final Type<ChunkUpdateS2CPacket> TYPE = new Type<>(WanderersJournal.id("chunk_update"));
    public static final StreamCodec<ByteBuf, ChunkUpdateS2CPacket> STREAM_CODEC = StreamCodec.composite(DimensionCodec.STREAM_CODEC, ChunkUpdateS2CPacket::dimension, Entry.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ENTRIES)), ChunkUpdateS2CPacket::entries, ChunkUpdateS2CPacket::new);

    @Override
    public Type<ChunkUpdateS2CPacket> type() {
        return TYPE;
    }

    public record Entry(int chunkX, int chunkZ, short tile, boolean heard) {

        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Entry::chunkX, ByteBufCodecs.VAR_INT, Entry::chunkZ, ByteBufCodecs.SHORT, Entry::tile, ByteBufCodecs.BOOL, Entry::heard, Entry::new);
    }
}
