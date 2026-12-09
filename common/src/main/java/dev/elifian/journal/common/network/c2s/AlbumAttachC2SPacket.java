package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AlbumAttachC2SPacket(int slot, int index, UUID entry) implements CustomPacketPayload {

    public static final Type<AlbumAttachC2SPacket> TYPE = new Type<>(WanderersJournal.id("album_attach"));
    public static final StreamCodec<ByteBuf, AlbumAttachC2SPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, AlbumAttachC2SPacket::slot, ByteBufCodecs.VAR_INT, AlbumAttachC2SPacket::index, UUIDUtil.STREAM_CODEC, AlbumAttachC2SPacket::entry, AlbumAttachC2SPacket::new);

    @Override
    public Type<AlbumAttachC2SPacket> type() {
        return TYPE;
    }
}
