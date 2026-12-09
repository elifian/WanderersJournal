package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.marker.MarkerRules;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PinSyncS2CPacket(List<UUID> pins) implements CustomPacketPayload {

    public static final Type<PinSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("pin_sync"));
    public static final StreamCodec<ByteBuf, PinSyncS2CPacket> STREAM_CODEC = UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list(MarkerRules.MAX_PINS)).map(PinSyncS2CPacket::new, PinSyncS2CPacket::pins);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
