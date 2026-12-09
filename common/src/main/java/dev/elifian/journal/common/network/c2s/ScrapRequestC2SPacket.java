package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ScrapRequestC2SPacket(UUID id) implements CustomPacketPayload {

    public static final int MAX_PENDING = 16;

    public static final Type<ScrapRequestC2SPacket> TYPE = new Type<>(WanderersJournal.id("scrap_request"));
    public static final StreamCodec<ByteBuf, ScrapRequestC2SPacket> STREAM_CODEC = UUIDUtil.STREAM_CODEC.map(ScrapRequestC2SPacket::new, ScrapRequestC2SPacket::id);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
