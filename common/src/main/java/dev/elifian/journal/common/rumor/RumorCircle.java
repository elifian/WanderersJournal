package dev.elifian.journal.common.rumor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
//#if MC >= 26.4
//$$ import net.minecraft.nbt.NbtAccounter;
//#endif

public record RumorCircle(UUID owner, ResourceLocation id, ResourceKey<Level> dimension, int x, int z, int radius, ResourceLocation marker, Optional<String> label, Optional<String> source) {

    private static final Codec<RumorCircle> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(RumorCircle::owner),
            ResourceLocation.CODEC.fieldOf("id").forGetter(RumorCircle::id),
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(RumorCircle::dimension),
            Codec.INT.fieldOf("x").forGetter(RumorCircle::x),
            Codec.INT.fieldOf("z").forGetter(RumorCircle::z),
            Codec.INT.fieldOf("radius").forGetter(RumorCircle::radius),
            ResourceLocation.CODEC.fieldOf("marker").forGetter(RumorCircle::marker),
            Codec.STRING.optionalFieldOf("label").forGetter(RumorCircle::label),
            Codec.STRING.optionalFieldOf("source").forGetter(RumorCircle::source)
    ).apply(instance, RumorCircle::new));

    public static final StreamCodec<ByteBuf, RumorCircle> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
