package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.JournalData;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record JournalDataS2CPacket(Optional<Delivery<?>> delivery) implements CustomPacketPayload {

    public static final Type<JournalDataS2CPacket> TYPE = new Type<>(WanderersJournal.id("journal_data"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalDataS2CPacket> STREAM_CODEC = StreamCodec.of(JournalDataS2CPacket::write, JournalDataS2CPacket::read);

    public static <T> JournalDataS2CPacket of(JournalData<T> data, Optional<T> value) {
        return new JournalDataS2CPacket(Optional.of(new Delivery<>(data, value)));
    }

    public void deliver() {
        delivery.ifPresent(Delivery::apply);
    }

    private static void write(RegistryFriendlyByteBuf buf, JournalDataS2CPacket packet) {
        packet.delivery.orElseThrow().write(buf);
    }

    private static JournalDataS2CPacket read(RegistryFriendlyByteBuf buf) {
        ResourceLocation id = ResourceLocation.STREAM_CODEC.decode(buf);
        Optional<ByteBuf> encoded = buf.readBoolean() ? Optional.of(buf.readSlice(buf.readVarInt())) : Optional.empty();
        return new JournalDataS2CPacket(JournalApi.journalData(id).map(data -> Delivery.read(data, encoded, buf)));
    }

    private static RegistryFriendlyByteBuf sibling(ByteBuf bytes, RegistryFriendlyByteBuf like) {
//#if MC >= 26.4
        //$$ return new RegistryFriendlyByteBuf(bytes, like.registries(), like.ids());
//#else
        return new RegistryFriendlyByteBuf(bytes, like.registryAccess());
//#endif
    }

    @Override
    public Type<JournalDataS2CPacket> type() {
        return TYPE;
    }

    public record Delivery<T>(JournalData<T> data, Optional<T> value) {

        private static <T> Delivery<T> read(JournalData<T> data, Optional<ByteBuf> encoded, RegistryFriendlyByteBuf buf) {
            return new Delivery<>(data, encoded.map(bytes -> data.streamCodec().decode(sibling(bytes, buf))));
        }

        private void write(RegistryFriendlyByteBuf buf) {
            ResourceLocation.STREAM_CODEC.encode(buf, data.id());
            buf.writeBoolean(value.isPresent());
            if (value.isEmpty()) return;
            RegistryFriendlyByteBuf encoded = sibling(Unpooled.buffer(), buf);
            data.streamCodec().encode(encoded, value.get());
            buf.writeVarInt(encoded.readableBytes());
            buf.writeBytes(encoded);
        }

        private void apply() {
            data.receive(value);
        }
    }
}
