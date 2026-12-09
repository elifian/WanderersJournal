package dev.elifian.journal.common.network.c2s;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.config.SettingValue;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ConfigEditC2SPacket(List<SettingValue> values) implements CustomPacketPayload {

    private static final int MAX_VALUES = 256;
    public static final Type<ConfigEditC2SPacket> TYPE = new Type<>(WanderersJournal.id("config_edit"));
    public static final StreamCodec<ByteBuf, ConfigEditC2SPacket> STREAM_CODEC = StreamCodec.composite(
            SettingValue.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_VALUES)), ConfigEditC2SPacket::values,
            ConfigEditC2SPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
