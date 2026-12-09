package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.scrap.ScrapArea;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ScrapTearC2SPacket(ScrapArea area) implements CustomPacketPayload {

    public static final Type<ScrapTearC2SPacket> TYPE = new Type<>(WanderersJournal.id("scrap_tear"));
    public static final StreamCodec<ByteBuf, ScrapTearC2SPacket> STREAM_CODEC = ScrapArea.STREAM_CODEC.map(ScrapTearC2SPacket::new, ScrapTearC2SPacket::area);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
