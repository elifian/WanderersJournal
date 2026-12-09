package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerInk;
import dev.elifian.journal.common.marker.Visibility;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MarkerSyncS2CPacket(boolean replace, Visibility defaultVisibility, MarkerInk ink, List<Marker> upserts, List<UUID> removed) implements CustomPacketPayload {

    public static final Type<MarkerSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("marker_sync"));
    public static final StreamCodec<ByteBuf, MarkerSyncS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, MarkerSyncS2CPacket::replace,
            Visibility.STREAM_CODEC, MarkerSyncS2CPacket::defaultVisibility,
            MarkerInk.STREAM_CODEC, MarkerSyncS2CPacket::ink,
            Marker.STREAM_CODEC.apply(ByteBufCodecs.list()), MarkerSyncS2CPacket::upserts,
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), MarkerSyncS2CPacket::removed,
            MarkerSyncS2CPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
