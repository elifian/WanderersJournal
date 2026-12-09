package dev.elifian.journal.common.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.scrap.ScrapArea;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;

public record MapScrap(UUID id, ScrapArea area) {

    public static final Codec<MapScrap> CODEC = RecordCodecBuilder.create(instance -> instance.group(UUIDUtil.CODEC.fieldOf("id").forGetter(MapScrap::id), ScrapArea.CODEC.fieldOf("area").forGetter(MapScrap::area)).apply(instance, MapScrap::new));
    public static final StreamCodec<ByteBuf, MapScrap> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, MapScrap::id, ScrapArea.STREAM_CODEC, MapScrap::area, MapScrap::new);
}
