package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.map.RegionPos;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record RegionSyncS2CPacket(ResourceKey<Level> dimension, RegionPos region, short[] tiles, long[] known, long[] heard) implements CustomPacketPayload {


    public static final Type<RegionSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("region_sync"));
    public static final StreamCodec<ByteBuf, RegionSyncS2CPacket> STREAM_CODEC = StreamCodec.of(RegionSyncS2CPacket::write, RegionSyncS2CPacket::read);

    @Override
    public Type<RegionSyncS2CPacket> type() {
        return TYPE;
    }

    private static void write(ByteBuf buffer, RegionSyncS2CPacket sync) {
        DimensionCodec.STREAM_CODEC.encode(buffer, sync.dimension);
        RegionPos.STREAM_CODEC.encode(buffer, sync.region);
        for (short tile : sync.tiles) VarInt.write(buffer, tile);
        for (long word : sync.known) buffer.writeLong(word);
        for (long word : sync.heard) buffer.writeLong(word);
    }

    private static RegionSyncS2CPacket read(ByteBuf buffer) {
        ResourceKey<Level> dimension = DimensionCodec.STREAM_CODEC.decode(buffer);
        RegionPos region = RegionPos.STREAM_CODEC.decode(buffer);
        short[] tiles = new short[RegionPos.CHUNKS];
        for (int i = 0; i < tiles.length; i++) tiles[i] = (short) VarInt.read(buffer);
        long[] known = new long[RegionPos.WORDS];
        for (int i = 0; i < known.length; i++) known[i] = buffer.readLong();
        long[] heard = new long[known.length];
        for (int i = 0; i < heard.length; i++) heard[i] = buffer.readLong();
        return new RegionSyncS2CPacket(dimension, region, tiles, known, heard);
    }
}
