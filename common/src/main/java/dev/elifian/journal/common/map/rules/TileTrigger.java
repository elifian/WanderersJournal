package dev.elifian.journal.common.map.rules;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

public record TileTrigger(List<BlockMatcher> blocks, int min, ResourceLocation tile, int priority, List<String> exceptBiomeNamespaces) {

    public static final Codec<TileTrigger> CODEC = RecordCodecBuilder.create(instance -> instance.group(RuleCodecs.listOrSingle(BlockMatcher.CODEC).fieldOf("blocks").forGetter(TileTrigger::blocks), Codec.intRange(1, 256).optionalFieldOf("min", 16).forGetter(TileTrigger::min), ResourceLocation.CODEC.fieldOf("tile").forGetter(TileTrigger::tile), Codec.INT.optionalFieldOf("priority", 0).forGetter(TileTrigger::priority), Codec.STRING.listOf().optionalFieldOf("except_biome_namespaces", List.of()).forGetter(TileTrigger::exceptBiomeNamespaces)).apply(instance, TileTrigger::new));
    public static final Codec<List<TileTrigger>> FILE_CODEC = RuleCodecs.listOrSingle(CODEC);

    public boolean matches(BlockState state) {
        for (BlockMatcher matcher : blocks) if (matcher.matches(state)) return true;
        return false;
    }
}
