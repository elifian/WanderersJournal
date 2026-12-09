package dev.elifian.journal.common.map.rules;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

public record BiomeRule(List<BiomeMatcher> biomes, ResourceLocation tile, Optional<ResourceLocation> hills, Optional<ResourceLocation> peaks, int priority) {

    public static final Codec<BiomeRule> CODEC = RecordCodecBuilder.create(instance -> instance.group(RuleCodecs.listOrSingle(BiomeMatcher.CODEC).fieldOf("biomes").forGetter(BiomeRule::biomes), ResourceLocation.CODEC.fieldOf("tile").forGetter(BiomeRule::tile), ResourceLocation.CODEC.optionalFieldOf("hills").forGetter(BiomeRule::hills), ResourceLocation.CODEC.optionalFieldOf("peaks").forGetter(BiomeRule::peaks), Codec.INT.optionalFieldOf("priority", 0).forGetter(BiomeRule::priority)).apply(instance, BiomeRule::new));
    public static final Codec<List<BiomeRule>> FILE_CODEC = RuleCodecs.listOrSingle(CODEC);

    public BiomeTile choice() {
        return new BiomeTile(tile, hills.orElse(null), peaks.orElse(null));
    }
}
