package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BestiaryAttachC2SPacket(int slot, int index, ResourceLocation entity) implements CustomPacketPayload {

    public static final Type<BestiaryAttachC2SPacket> TYPE = new Type<>(WanderersJournal.id("bestiary_attach"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BestiaryAttachC2SPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, BestiaryAttachC2SPacket::slot, ByteBufCodecs.VAR_INT, BestiaryAttachC2SPacket::index, ResourceLocation.STREAM_CODEC, BestiaryAttachC2SPacket::entity, BestiaryAttachC2SPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
