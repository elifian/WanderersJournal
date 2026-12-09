package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.config.SettingValue;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ConfigSyncS2CPacket(List<SettingValue> values, boolean editable) implements CustomPacketPayload {

    public static final Type<ConfigSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("config_sync"));
    public static final StreamCodec<ByteBuf, ConfigSyncS2CPacket> STREAM_CODEC = StreamCodec.composite(
            SettingValue.STREAM_CODEC.apply(ByteBufCodecs.list()), ConfigSyncS2CPacket::values,
            ByteBufCodecs.BOOL, ConfigSyncS2CPacket::editable,
            ConfigSyncS2CPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
