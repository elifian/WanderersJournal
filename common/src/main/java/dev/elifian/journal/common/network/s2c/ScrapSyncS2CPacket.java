package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.scrap.TornAreas;
import dev.elifian.journal.common.scrap.TornPatch;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ScrapSyncS2CPacket(int maxSize, List<TornPatch> torn) implements CustomPacketPayload {

    public static final Type<ScrapSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("scrap_sync"));
    public static final StreamCodec<ByteBuf, ScrapSyncS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScrapSyncS2CPacket::maxSize,
            TornPatch.STREAM_CODEC.apply(ByteBufCodecs.list(TornAreas.MAX_PER_OWNER)), ScrapSyncS2CPacket::torn,
            ScrapSyncS2CPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
