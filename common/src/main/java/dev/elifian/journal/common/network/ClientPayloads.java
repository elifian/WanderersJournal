package dev.elifian.journal.common.network;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class ClientPayloads {

    private static final Map<CustomPacketPayload.Type<?>, Consumer<CustomPacketPayload>> HANDLERS = new HashMap<>();

    private ClientPayloads() {
    }

    public static <T extends CustomPacketPayload> void bind(CustomPacketPayload.Type<T> type, Class<T> payloadClass, Consumer<T> handler) {
        HANDLERS.put(type, payload -> handler.accept(payloadClass.cast(payload)));
    }

    public static void accept(CustomPacketPayload payload) {
        Consumer<CustomPacketPayload> handler = HANDLERS.get(payload.type());
        if (handler != null) handler.accept(payload);
    }
}
