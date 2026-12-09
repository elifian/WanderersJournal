package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.network.c2s.JournalReadingC2SPacket;
import dev.elifian.journal.common.network.s2c.JournalReadingSyncS2CPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class OpenJournal {

    private static final Map<Integer, InteractionHand> REMOTE = new HashMap<>();
    private static @Nullable ItemStack localStack;

    private OpenJournal() {
    }

    static void begin(Player player, ItemStack stack) {
        localStack = stack;
        InteractionHand hand = null;
        if (player.getMainHandItem() == stack) hand = InteractionHand.MAIN_HAND;
        else if (player.getOffhandItem() == stack) hand = InteractionHand.OFF_HAND;
        ServerJournal.send(new JournalReadingC2SPacket(Optional.ofNullable(hand)));
    }

    static void end() {
        if (localStack == null) return;
        localStack = null;
        ServerJournal.send(new JournalReadingC2SPacket(Optional.empty()));
    }

    public static void accept(JournalReadingSyncS2CPacket sync) {
        if (sync.hand().isPresent()) REMOTE.put(sync.entityId(), sync.hand().get());
        else REMOTE.remove(sync.entityId());
    }

    public static void reset() {
        localStack = null;
        REMOTE.clear();
    }

    public static boolean isOpen(ItemStack stack, @Nullable LivingEntity holder) {
        if (holder == null) return false;
        Minecraft minecraft = Minecraft.getInstance();
        if (holder == minecraft.player) return stack == localStack && minecraft.screen instanceof JournalScreen;
        InteractionHand hand = REMOTE.get(holder.getId());
        return hand != null && holder.getItemInHand(hand) == stack;
    }
}
