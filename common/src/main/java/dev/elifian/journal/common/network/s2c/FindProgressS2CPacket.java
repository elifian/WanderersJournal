package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FindProgressS2CPacket(boolean replace, List<ResourceLocation> found, List<CatalogPhoto> photos, List<ResourceLocation> detached) implements CustomPacketPayload {

    public static final Type<FindProgressS2CPacket> TYPE = new Type<>(WanderersJournal.id("find_progress"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FindProgressS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, FindProgressS2CPacket::replace,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), FindProgressS2CPacket::found,
            CatalogPhoto.STREAM_CODEC.apply(ByteBufCodecs.list()), FindProgressS2CPacket::photos,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), FindProgressS2CPacket::detached,
            FindProgressS2CPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
