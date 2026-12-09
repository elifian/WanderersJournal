package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.BestiaryEntry;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BestiaryDataS2CPacket(boolean replace, List<BestiaryEntry> entries) implements CustomPacketPayload {

    public static final Type<BestiaryDataS2CPacket> TYPE = new Type<>(WanderersJournal.id("bestiary_data"));
    public static final StreamCodec<ByteBuf, BestiaryDataS2CPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, BestiaryDataS2CPacket::replace, BestiaryEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), BestiaryDataS2CPacket::entries, BestiaryDataS2CPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
