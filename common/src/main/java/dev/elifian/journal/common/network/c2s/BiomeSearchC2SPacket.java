package dev.elifian.journal.common.network.c2s;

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

public record BiomeSearchC2SPacket(int search, ResourceKey<Level> dimension, List<ResourceLocation> biomes) implements CustomPacketPayload {

    public static final int MAX_BIOMES = 256;

    public static final Type<BiomeSearchC2SPacket> TYPE = new Type<>(WanderersJournal.id("biome_search"));
    public static final StreamCodec<ByteBuf, BiomeSearchC2SPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, BiomeSearchC2SPacket::search, DimensionCodec.STREAM_CODEC, BiomeSearchC2SPacket::dimension, ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_BIOMES)), BiomeSearchC2SPacket::biomes, BiomeSearchC2SPacket::new);

    @Override
    public Type<BiomeSearchC2SPacket> type() {
        return TYPE;
    }
}
