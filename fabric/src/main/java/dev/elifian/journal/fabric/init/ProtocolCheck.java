package dev.elifian.journal.fabric.init;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.network.NetworkProtocol;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.ServerLoginConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerLoginNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;

public final class ProtocolCheck {

    public static final ResourceLocation CHANNEL = WanderersJournal.id("protocol");

    private ProtocolCheck() {
    }

    static void register() {
        ServerLoginConnectionEvents.QUERY_START.register((handler, server, sender, synchronizer) -> sender.sendPacket(CHANNEL, PacketByteBufs.empty()));
        ServerLoginNetworking.registerGlobalReceiver(CHANNEL, ProtocolCheck::check);
    }

    private static void check(MinecraftServer server, ServerLoginPacketListenerImpl handler, boolean understood, FriendlyByteBuf answer, ServerLoginNetworking.LoginSynchronizer synchronizer, PacketSender sender) {
        if (!understood) {
            handler.disconnect(NetworkProtocol.missingText());
            return;
        }
        String client = answer.readUtf();
        if (!client.equals(NetworkProtocol.VERSION)) {
            handler.disconnect(Component.translatableWithFallback("disconnect.wanderers_journal.protocol", "Wanderer's Journal differs from the server: network protocol %s here, %s on the server", client, NetworkProtocol.VERSION));
        }
    }
}
