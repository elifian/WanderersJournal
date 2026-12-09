package dev.elifian.journal.common.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record MapCopy(String owner, String author) {

    public static final Codec<MapCopy> CODEC = RecordCodecBuilder.create(instance -> instance.group(Codec.STRING.fieldOf("owner").forGetter(MapCopy::owner), Codec.STRING.fieldOf("author").forGetter(MapCopy::author)).apply(instance, MapCopy::new));
    public static final StreamCodec<ByteBuf, MapCopy> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, MapCopy::owner, ByteBufCodecs.STRING_UTF8, MapCopy::author, MapCopy::new);
}
