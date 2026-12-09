package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.scrap.ScrapSnapshot;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ScrapDataS2CPacket(UUID id, ScrapSnapshot snapshot) implements CustomPacketPayload {

    public static final Type<ScrapDataS2CPacket> TYPE = new Type<>(WanderersJournal.id("scrap_data"));
    public static final StreamCodec<ByteBuf, ScrapDataS2CPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ScrapDataS2CPacket::id,
            ScrapSnapshot.STREAM_CODEC, ScrapDataS2CPacket::snapshot,
            ScrapDataS2CPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
