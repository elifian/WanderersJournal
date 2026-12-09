package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.album.AlbumEntry;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AlbumWriteC2SPacket(UUID entry, String text) implements CustomPacketPayload {

    public static final Type<AlbumWriteC2SPacket> TYPE = new Type<>(WanderersJournal.id("album_write"));
    public static final StreamCodec<ByteBuf, AlbumWriteC2SPacket> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, AlbumWriteC2SPacket::entry, ByteBufCodecs.stringUtf8(AlbumEntry.MAX_TEXT), AlbumWriteC2SPacket::text, AlbumWriteC2SPacket::new);

    @Override
    public Type<AlbumWriteC2SPacket> type() {
        return TYPE;
    }
}
