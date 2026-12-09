package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record BiomeRequestC2SPacket(ResourceKey<Level> dimension, int chunkX, int chunkZ) implements CustomPacketPayload {

    public static final Type<BiomeRequestC2SPacket> TYPE = new Type<>(WanderersJournal.id("biome_request"));
    public static final StreamCodec<ByteBuf, BiomeRequestC2SPacket> STREAM_CODEC = StreamCodec.composite(DimensionCodec.STREAM_CODEC, BiomeRequestC2SPacket::dimension, ByteBufCodecs.VAR_INT, BiomeRequestC2SPacket::chunkX, ByteBufCodecs.VAR_INT, BiomeRequestC2SPacket::chunkZ, BiomeRequestC2SPacket::new);

    @Override
    public Type<BiomeRequestC2SPacket> type() {
        return TYPE;
    }
}
