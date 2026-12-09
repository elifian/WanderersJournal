package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.stroke.Stroke;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record StrokeRequestC2SPacket(Stroke stroke, boolean delete) implements CustomPacketPayload {

    public static final Type<StrokeRequestC2SPacket> TYPE = new Type<>(WanderersJournal.id("stroke_request"));
    public static final StreamCodec<ByteBuf, StrokeRequestC2SPacket> STREAM_CODEC = StreamCodec.composite(
            Stroke.STREAM_CODEC, StrokeRequestC2SPacket::stroke,
            ByteBufCodecs.BOOL, StrokeRequestC2SPacket::delete,
            StrokeRequestC2SPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
