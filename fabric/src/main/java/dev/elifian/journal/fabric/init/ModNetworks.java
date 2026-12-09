package dev.elifian.journal.fabric.init;

import dev.elifian.journal.common.network.NetworkProtocol;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class ModNetworks {

    private static final List<CustomPacketPayload.Type<?>> CLIENTBOUND = new ArrayList<>();

    private ModNetworks() {
    }

    public static void register() {
        ProtocolCheck.register();
        NetworkProtocol.register(new NetworkProtocol.Registrar() {
            @Override
            public <T extends CustomPacketPayload> void s2c(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
                PayloadTypeRegistry.playS2C().register(type, codec);
                CLIENTBOUND.add(type);
            }

            @Override
            public <T extends CustomPacketPayload> void c2s(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<ServerPlayer, T> handler) {
                PayloadTypeRegistry.playC2S().register(type, codec);
                ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(context.player(), payload));
            }
        });
    }

    public static List<CustomPacketPayload.Type<?>> clientbound() {
        return CLIENTBOUND;
    }
}
