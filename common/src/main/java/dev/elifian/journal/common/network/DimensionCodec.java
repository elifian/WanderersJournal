package dev.elifian.journal.common.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class DimensionCodec {

    public static final StreamCodec<ByteBuf, ResourceKey<Level>> STREAM_CODEC = ResourceKey.streamCodec(Registries.DIMENSION);

    private DimensionCodec() {
    }
}
