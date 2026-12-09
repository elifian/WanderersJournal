package dev.elifian.journal.common.config;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record SettingValue(String path, String text) {

    public static final StreamCodec<ByteBuf, SettingValue> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SettingValue::path,
            ByteBufCodecs.STRING_UTF8, SettingValue::text,
            SettingValue::new);
}
