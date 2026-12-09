package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.marker.Marker;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MarkerRequestC2SPacket(Marker marker, boolean delete) implements CustomPacketPayload {

    public static final Type<MarkerRequestC2SPacket> TYPE = new Type<>(WanderersJournal.id("marker_request"));
    public static final StreamCodec<ByteBuf, MarkerRequestC2SPacket> STREAM_CODEC = StreamCodec.composite(
            Marker.STREAM_CODEC, MarkerRequestC2SPacket::marker,
            ByteBufCodecs.BOOL, MarkerRequestC2SPacket::delete,
            MarkerRequestC2SPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
