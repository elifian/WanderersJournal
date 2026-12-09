package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public record PaletteSyncS2CPacket(ResourceKey<Level> dimension, int start, List<ResourceLocation> ids) implements CustomPacketPayload {

    public static final Type<PaletteSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("palette_sync"));
    public static final StreamCodec<ByteBuf, PaletteSyncS2CPacket> STREAM_CODEC = StreamCodec.composite(DimensionCodec.STREAM_CODEC, PaletteSyncS2CPacket::dimension, ByteBufCodecs.VAR_INT, PaletteSyncS2CPacket::start, ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), PaletteSyncS2CPacket::ids, PaletteSyncS2CPacket::new);

    @Override
    public Type<PaletteSyncS2CPacket> type() {
        return TYPE;
    }
}
