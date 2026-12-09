package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BestiaryDetachC2SPacket(ResourceLocation entity) implements CustomPacketPayload {

    public static final Type<BestiaryDetachC2SPacket> TYPE = new Type<>(WanderersJournal.id("bestiary_detach"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BestiaryDetachC2SPacket> STREAM_CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, BestiaryDetachC2SPacket::entity, BestiaryDetachC2SPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
