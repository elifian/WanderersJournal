package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.network.c2s.JournalReadingC2SPacket;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

public record JournalReadingSyncS2CPacket(int entityId, Optional<InteractionHand> hand) implements CustomPacketPayload {

    public static final Type<JournalReadingSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("journal_reading_sync"));
    public static final StreamCodec<ByteBuf, JournalReadingSyncS2CPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, JournalReadingSyncS2CPacket::entityId, ByteBufCodecs.optional(JournalReadingC2SPacket.HAND), JournalReadingSyncS2CPacket::hand, JournalReadingSyncS2CPacket::new);

    @Override
    public Type<JournalReadingSyncS2CPacket> type() {
        return TYPE;
    }
}
