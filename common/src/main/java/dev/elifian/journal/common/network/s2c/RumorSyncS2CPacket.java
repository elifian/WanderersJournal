package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.rumor.RumorCircle;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RumorSyncS2CPacket(List<RumorCircle> rumors) implements CustomPacketPayload {

    public static final Type<RumorSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("rumor_sync"));
    public static final StreamCodec<ByteBuf, RumorSyncS2CPacket> STREAM_CODEC = RumorCircle.STREAM_CODEC.apply(ByteBufCodecs.list()).map(RumorSyncS2CPacket::new, RumorSyncS2CPacket::rumors);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
