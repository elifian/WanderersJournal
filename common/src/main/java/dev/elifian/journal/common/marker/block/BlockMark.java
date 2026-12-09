package dev.elifian.journal.common.marker.block;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public record BlockMark(Block block, Optional<ResourceLocation> rule, String label) {

    public static final Codec<BlockMark> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(BlockMark::block),
            ResourceLocation.CODEC.optionalFieldOf("rule").forGetter(BlockMark::rule),
            Codec.STRING.optionalFieldOf("label", "").forGetter(BlockMark::label)
    ).apply(instance, BlockMark::new));
}
