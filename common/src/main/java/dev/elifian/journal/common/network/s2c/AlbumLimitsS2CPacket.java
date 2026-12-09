package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AlbumLimitsS2CPacket(int maxEntries, int maxText) implements CustomPacketPayload {

    public static final Type<AlbumLimitsS2CPacket> TYPE = new Type<>(WanderersJournal.id("album_limits"));
    public static final StreamCodec<ByteBuf, AlbumLimitsS2CPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, AlbumLimitsS2CPacket::maxEntries, ByteBufCodecs.VAR_INT, AlbumLimitsS2CPacket::maxText, AlbumLimitsS2CPacket::new);

    @Override
    public Type<AlbumLimitsS2CPacket> type() {
        return TYPE;
    }
}
