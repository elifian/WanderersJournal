package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record TeammateSyncS2CPacket(List<Teammate> teammates) implements CustomPacketPayload {

    public static final int MAX_TEAMMATES = 256;
    public static final Type<TeammateSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("teammate_sync"));
    public static final StreamCodec<ByteBuf, TeammateSyncS2CPacket> STREAM_CODEC = Teammate.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_TEAMMATES)).map(TeammateSyncS2CPacket::new, TeammateSyncS2CPacket::teammates);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Teammate(UUID id, String name, ResourceKey<Level> dim, int x, int z, float yaw) {

        public static final StreamCodec<ByteBuf, Teammate> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Teammate::id,
                ByteBufCodecs.stringUtf8(64), Teammate::name,
                DimensionCodec.STREAM_CODEC, Teammate::dim,
                ByteBufCodecs.VAR_INT, Teammate::x,
                ByteBufCodecs.VAR_INT, Teammate::z,
                ByteBufCodecs.FLOAT, Teammate::yaw,
                Teammate::new);
    }
}
