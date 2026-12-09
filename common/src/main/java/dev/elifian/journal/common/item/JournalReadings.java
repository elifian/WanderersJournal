package dev.elifian.journal.common.item;

import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.JournalReadingC2SPacket;
import dev.elifian.journal.common.network.s2c.JournalReadingSyncS2CPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;

public final class JournalReadings {

    private static final Map<UUID, InteractionHand> READING = new HashMap<>();

    private JournalReadings() {
    }

    public static void handle(ServerPlayer player, JournalReadingC2SPacket payload) {
        InteractionHand hand = payload.hand().filter(held -> JournalItems.isJournal(player.getItemInHand(held))).orElse(null);
        set(player, hand);
    }

    public static void clear(ServerPlayer player) {
        set(player, null);
    }

    public static void sendTo(ServerPlayer tracker, ServerPlayer target) {
        InteractionHand hand = READING.get(target.getUUID());
        if (hand != null) {
            NetworkProtocol.send(tracker, new JournalReadingSyncS2CPacket(target.getId(), Optional.of(hand)));
        }
    }

    private static void set(ServerPlayer player, @Nullable InteractionHand hand) {
        InteractionHand previous = hand == null ? READING.remove(player.getUUID()) : READING.put(player.getUUID(), hand);
        if (previous == hand) return;
        NetworkProtocol.broadcast(player, new JournalReadingSyncS2CPacket(player.getId(), Optional.ofNullable(hand)));
    }
}
