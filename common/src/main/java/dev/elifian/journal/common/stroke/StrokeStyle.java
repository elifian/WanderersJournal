package dev.elifian.journal.common.stroke;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record StrokeStyle(ResourceLocation id, float dash, float gap, int order) {

    public static final float MAX_PATTERN = 64.0f;
    public static final StrokeStyle SOLID = new StrokeStyle(WanderersJournal.id("solid"), 0.0f, 0.0f, 0);
    public static final List<StrokeStyle> BUILT_IN = List.of(SOLID, new StrokeStyle(WanderersJournal.id("dashed"), 4.0f, 3.0f, 1), new StrokeStyle(WanderersJournal.id("dotted"), 0.0f, 2.0f, 2));

    public static final Codec<ResourceLocation> ID_CODEC = Codec.STRING.comapFlatMap(StrokeStyle::parseId, StrokeStyle::writeId);
    public static final Codec<StrokeStyle> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(StrokeStyle::id),
            Codec.floatRange(0.0f, MAX_PATTERN).optionalFieldOf("dash", 0.0f).forGetter(StrokeStyle::dash),
            Codec.floatRange(0.0f, MAX_PATTERN).optionalFieldOf("gap", 0.0f).forGetter(StrokeStyle::gap),
            Codec.INT.optionalFieldOf("order", 0).forGetter(StrokeStyle::order)
    ).apply(instance, StrokeStyle::new));
    public static final StreamCodec<ByteBuf, StrokeStyle> STREAM_CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, StrokeStyle::id, ByteBufCodecs.FLOAT, StrokeStyle::dash, ByteBufCodecs.FLOAT, StrokeStyle::gap, ByteBufCodecs.VAR_INT, StrokeStyle::order, StrokeStyle::new);

    public boolean solid() {
        return gap <= 0.0f;
    }

    private static DataResult<ResourceLocation> parseId(String text) {
        return ResourceLocation.read(text.indexOf(':') < 0 ? WanderersJournal.MOD_ID + ":" + text : text);
    }

    private static String writeId(ResourceLocation id) {
        return id.getNamespace().equals(WanderersJournal.MOD_ID) ? id.getPath() : id.toString();
    }
}
