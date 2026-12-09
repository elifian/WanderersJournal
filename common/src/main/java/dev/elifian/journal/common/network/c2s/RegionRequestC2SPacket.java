package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.map.RegionPos;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record RegionRequestC2SPacket(ResourceKey<Level> dimension, List<RegionPos> regions) implements CustomPacketPayload {

    public static final int MAX_REGIONS = 16;
    public static final Type<RegionRequestC2SPacket> TYPE = new Type<>(WanderersJournal.id("region_request"));
    public static final StreamCodec<ByteBuf, RegionRequestC2SPacket> STREAM_CODEC = StreamCodec.composite(DimensionCodec.STREAM_CODEC, RegionRequestC2SPacket::dimension, RegionPos.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_REGIONS)), RegionRequestC2SPacket::regions, RegionRequestC2SPacket::new);

    @Override
    public Type<RegionRequestC2SPacket> type() {
        return TYPE;
    }
}
