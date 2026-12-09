package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.stroke.Stroke;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record StrokeSyncS2CPacket(boolean full, boolean freeInk, List<Stroke> upserts, List<UUID> removed) implements CustomPacketPayload {

    public static final Type<StrokeSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("stroke_sync"));
    public static final StreamCodec<ByteBuf, StrokeSyncS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, StrokeSyncS2CPacket::full,
            ByteBufCodecs.BOOL, StrokeSyncS2CPacket::freeInk,
            Stroke.STREAM_CODEC.apply(ByteBufCodecs.list()), StrokeSyncS2CPacket::upserts,
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), StrokeSyncS2CPacket::removed,
            StrokeSyncS2CPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
