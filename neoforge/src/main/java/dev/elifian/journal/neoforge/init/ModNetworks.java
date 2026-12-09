package dev.elifian.journal.neoforge.init;

import dev.elifian.journal.common.network.ClientPayloads;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.s2c.PaletteSyncS2CPacket;
import java.util.function.BiConsumer;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetworks {

    private ModNetworks() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(RegisterPayloadHandlersEvent.class, ModNetworks::onRegisterPayloads);
        modEventBus.addListener(RegisterConfigurationTasksEvent.class, ModNetworks::refuseWithoutJournal);
    }

    private static void refuseWithoutJournal(RegisterConfigurationTasksEvent event) {
        ServerConfigurationPacketListener listener = event.getListener();
        if (!NetworkRegistry.hasChannel(listener.getConnection(), ConnectionProtocol.PLAY, PaletteSyncS2CPacket.TYPE.id())) {
            listener.disconnect(NetworkProtocol.missingText());
        }
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(NetworkProtocol.VERSION).optional();
        NetworkProtocol.register(new NetworkProtocol.Registrar() {
            @Override
            public <T extends CustomPacketPayload> void s2c(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
                registrar.playToClient(type, codec, (payload, context) -> ClientPayloads.accept(payload));
            }

            @Override
            public <T extends CustomPacketPayload> void c2s(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<ServerPlayer, T> handler) {
                registrar.playToServer(type, codec, (payload, context) -> handler.accept((ServerPlayer) context.player(), payload));
            }
        });
    }
}
