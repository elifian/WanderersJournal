package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AlbumRemoveC2SPacket(UUID entry, boolean whole) implements CustomPacketPayload {

    public static final Type<AlbumRemoveC2SPacket> TYPE = new Type<>(WanderersJournal.id("album_remove"));
    public static final StreamCodec<ByteBuf, AlbumRemoveC2SPacket> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, AlbumRemoveC2SPacket::entry, ByteBufCodecs.BOOL, AlbumRemoveC2SPacket::whole, AlbumRemoveC2SPacket::new);

    @Override
    public Type<AlbumRemoveC2SPacket> type() {
        return TYPE;
    }
}
