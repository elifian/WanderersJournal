package dev.elifian.journal.common.client;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.local.LocalJournal;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.network.c2s.RegionRequestC2SPacket;
import dev.elifian.journal.common.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class ServerJournal {

    private static Presence presence = Presence.OFFLINE;
    private static ClientOnlyMode clientOnlyMode = ClientOnlyMode.AUTO;

    private ServerJournal() {
    }

    public static void join() {
        presence = Services.PLATFORM.serverHasChannel(RegionRequestC2SPacket.TYPE) ? Presence.SERVER : Presence.ABSENT;
        ClientModules.presenceChanged();
    }

    public static void leave() {
        presence = Presence.OFFLINE;
        LocalJournal.stop();
        ClientModules.leave();
    }

    public static void setClientOnlyMode(ClientOnlyMode mode) {
        clientOnlyMode = mode;
    }

    public static boolean present() {
        return presence == Presence.SERVER;
    }

    public static boolean unknownToServer(ItemStack stack) {
        return presence == Presence.ABSENT && BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(WanderersJournal.MOD_ID);
    }

    public static boolean local() {
        return presence == Presence.ABSENT && clientOnlyMode == ClientOnlyMode.AUTO;
    }

    public static boolean usable() {
        return present() || local();
    }

    public static ItemStack journal(Player player) {
        return local() ? JournalItems.withCompass(new ItemStack(JournalItems.journal())) : JournalItems.find(player);
    }

    public static void send(CustomPacketPayload payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        if (present()) connection.send(new ServerboundCustomPayloadPacket(payload));
        else if (local()) LocalJournal.handle(payload);
    }

    private enum Presence {
        OFFLINE,
        SERVER,
        ABSENT
    }
}
