package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

public record JournalReadingC2SPacket(Optional<InteractionHand> hand) implements CustomPacketPayload {

    public static final Type<JournalReadingC2SPacket> TYPE = new Type<>(WanderersJournal.id("journal_reading"));
    public static final StreamCodec<ByteBuf, InteractionHand> HAND = ByteBufCodecs.BOOL.map(offhand -> offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
            hand -> hand == InteractionHand.OFF_HAND);
    public static final StreamCodec<ByteBuf, JournalReadingC2SPacket> STREAM_CODEC = ByteBufCodecs.optional(HAND).map(JournalReadingC2SPacket::new, JournalReadingC2SPacket::hand);

    @Override
    public Type<JournalReadingC2SPacket> type() {
        return TYPE;
    }
}
