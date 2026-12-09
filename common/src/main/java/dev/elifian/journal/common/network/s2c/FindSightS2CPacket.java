package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FindSightS2CPacket(Optional<ResourceLocation> find, int totalTicks) implements CustomPacketPayload {

    public static final Type<FindSightS2CPacket> TYPE = new Type<>(WanderersJournal.id("find_sight"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FindSightS2CPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), FindSightS2CPacket::find, ByteBufCodecs.VAR_INT, FindSightS2CPacket::totalTicks, FindSightS2CPacket::new);

    public static FindSightS2CPacket none() {
        return new FindSightS2CPacket(Optional.empty(), 0);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
