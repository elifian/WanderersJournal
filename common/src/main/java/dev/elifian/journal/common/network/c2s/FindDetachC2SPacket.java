package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FindDetachC2SPacket(ResourceLocation find) implements CustomPacketPayload {

    public static final Type<FindDetachC2SPacket> TYPE = new Type<>(WanderersJournal.id("find_detach"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FindDetachC2SPacket> STREAM_CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, FindDetachC2SPacket::find, FindDetachC2SPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
