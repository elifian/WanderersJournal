package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FindAttachC2SPacket(int slot, int index, ResourceLocation find) implements CustomPacketPayload {

    public static final Type<FindAttachC2SPacket> TYPE = new Type<>(WanderersJournal.id("find_attach"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FindAttachC2SPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FindAttachC2SPacket::slot, ByteBufCodecs.VAR_INT, FindAttachC2SPacket::index, ResourceLocation.STREAM_CODEC, FindAttachC2SPacket::find, FindAttachC2SPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
