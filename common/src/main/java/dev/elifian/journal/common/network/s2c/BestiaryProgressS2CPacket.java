package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record BestiaryProgressS2CPacket(boolean replace, List<ResourceLocation> discovered, List<CatalogPhoto> photos, List<ResourceLocation> detached, List<Look> looks) implements CustomPacketPayload {

    public static final Type<BestiaryProgressS2CPacket> TYPE = new Type<>(WanderersJournal.id("bestiary_progress"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BestiaryProgressS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BestiaryProgressS2CPacket::replace,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), BestiaryProgressS2CPacket::discovered,
            CatalogPhoto.STREAM_CODEC.apply(ByteBufCodecs.list()), BestiaryProgressS2CPacket::photos,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), BestiaryProgressS2CPacket::detached,
            Look.STREAM_CODEC.apply(ByteBufCodecs.list()), BestiaryProgressS2CPacket::looks,
            BestiaryProgressS2CPacket::new);

    public static BestiaryProgressS2CPacket added(List<ResourceLocation> discovered, List<CatalogPhoto> photos, List<Look> looks) {
        return new BestiaryProgressS2CPacket(false, discovered, photos, List.of(), looks);
    }

    public static BestiaryProgressS2CPacket detached(ResourceLocation entity) {
        return new BestiaryProgressS2CPacket(false, List.of(), List.of(), List.of(entity), List.of());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Look(ResourceLocation entity, CompoundTag tag) {

        public static final StreamCodec<RegistryFriendlyByteBuf, Look> STREAM_CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, Look::entity, ByteBufCodecs.COMPOUND_TAG, Look::tag, Look::new);
    }
}
