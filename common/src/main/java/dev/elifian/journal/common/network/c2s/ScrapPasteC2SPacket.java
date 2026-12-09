package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ScrapPasteC2SPacket(UUID id) implements CustomPacketPayload {

    public static final Type<ScrapPasteC2SPacket> TYPE = new Type<>(WanderersJournal.id("scrap_paste"));
    public static final StreamCodec<ByteBuf, ScrapPasteC2SPacket> STREAM_CODEC = UUIDUtil.STREAM_CODEC.map(ScrapPasteC2SPacket::new, ScrapPasteC2SPacket::id);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
