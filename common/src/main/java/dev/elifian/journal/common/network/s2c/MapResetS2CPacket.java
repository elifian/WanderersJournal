package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MapResetS2CPacket() implements CustomPacketPayload {

    public static final Type<MapResetS2CPacket> TYPE = new Type<>(WanderersJournal.id("map_reset"));
    public static final StreamCodec<ByteBuf, MapResetS2CPacket> STREAM_CODEC = StreamCodec.unit(new MapResetS2CPacket());

    @Override
    public Type<MapResetS2CPacket> type() {
        return TYPE;
    }
}
