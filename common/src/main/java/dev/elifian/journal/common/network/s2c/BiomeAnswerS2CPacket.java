package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public record BiomeAnswerS2CPacket(ResourceKey<Level> dimension, int chunkX, int chunkZ, Optional<ResourceLocation> biome) implements CustomPacketPayload {

    public static final Type<BiomeAnswerS2CPacket> TYPE = new Type<>(WanderersJournal.id("biome_answer"));
    public static final StreamCodec<ByteBuf, BiomeAnswerS2CPacket> STREAM_CODEC = StreamCodec.composite(DimensionCodec.STREAM_CODEC, BiomeAnswerS2CPacket::dimension, ByteBufCodecs.VAR_INT, BiomeAnswerS2CPacket::chunkX, ByteBufCodecs.VAR_INT, BiomeAnswerS2CPacket::chunkZ, ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), BiomeAnswerS2CPacket::biome, BiomeAnswerS2CPacket::new);

    @Override
    public Type<BiomeAnswerS2CPacket> type() {
        return TYPE;
    }
}
