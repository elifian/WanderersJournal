package dev.elifian.journal.common.scrap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.function.Function;
import net.minecraft.core.SectionPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record ScrapArea(ResourceKey<Level> dimension, int x, int z, int width, int height) {

    public static final int MAX_SIDE = 4096;

    public static final Codec<ScrapArea> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(ScrapArea::dimension),
            Codec.intRange(-Level.MAX_LEVEL_SIZE, Level.MAX_LEVEL_SIZE).fieldOf("x").forGetter(ScrapArea::x),
            Codec.intRange(-Level.MAX_LEVEL_SIZE, Level.MAX_LEVEL_SIZE).fieldOf("z").forGetter(ScrapArea::z),
            Codec.intRange(1, MAX_SIDE).fieldOf("width").forGetter(ScrapArea::width),
            Codec.intRange(1, MAX_SIDE).fieldOf("height").forGetter(ScrapArea::height)
    ).apply(instance, ScrapArea::new));

    public static final StreamCodec<ByteBuf, ScrapArea> STREAM_CODEC = StreamCodec.composite(
            DimensionCodec.STREAM_CODEC, ScrapArea::dimension,
            ByteBufCodecs.VAR_INT, ScrapArea::x,
            ByteBufCodecs.VAR_INT, ScrapArea::z,
            ByteBufCodecs.VAR_INT, ScrapArea::width,
            ByteBufCodecs.VAR_INT, ScrapArea::height,
            ScrapArea::new).map(ScrapArea::checked, Function.identity());

    private static ScrapArea checked(ScrapArea area) {
        if (Math.abs(area.x) > Level.MAX_LEVEL_SIZE || Math.abs(area.z) > Level.MAX_LEVEL_SIZE || area.width < 1 || area.height < 1 || area.width > MAX_SIDE || area.height > MAX_SIDE) {
            throw new DecoderException("Scrap area " + area);
        }
        return area;
    }

    public int minChunkX() {
        return SectionPos.blockToSectionCoord(x);
    }

    public int minChunkZ() {
        return SectionPos.blockToSectionCoord(z);
    }

    public int maxChunkX() {
        return SectionPos.blockToSectionCoord(x + width - 1);
    }

    public int maxChunkZ() {
        return SectionPos.blockToSectionCoord(z + height - 1);
    }

    public boolean contains(int blockX, int blockZ) {
        return blockX >= x && blockX < x + width && blockZ >= z && blockZ < z + height;
    }

    public boolean touches(int minX, int minZ, int maxX, int maxZ) {
        return maxX >= x && minX < x + width && maxZ >= z && minZ < z + height;
    }
}
