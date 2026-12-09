package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.find.FindEntry;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record FindDataS2CPacket(boolean replace, List<FindEntry> entries) implements CustomPacketPayload {

    public static final Type<FindDataS2CPacket> TYPE = new Type<>(WanderersJournal.id("find_data"));
    public static final StreamCodec<ByteBuf, FindDataS2CPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, FindDataS2CPacket::replace, FindEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), FindDataS2CPacket::entries, FindDataS2CPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
