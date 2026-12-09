package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PinMarkerC2SPacket(UUID marker, boolean pinned) implements CustomPacketPayload {

    public static final Type<PinMarkerC2SPacket> TYPE = new Type<>(WanderersJournal.id("pin_marker"));
    public static final StreamCodec<ByteBuf, PinMarkerC2SPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, PinMarkerC2SPacket::marker,
            ByteBufCodecs.BOOL, PinMarkerC2SPacket::pinned,
            PinMarkerC2SPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
