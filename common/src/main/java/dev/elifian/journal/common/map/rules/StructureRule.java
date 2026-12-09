package dev.elifian.journal.common.map.rules;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

public record StructureRule(List<ResourceLocation> pieces, List<ResourceLocation> structures, Optional<ResourceLocation> tile, Optional<ResourceLocation> tileX, Optional<ResourceLocation> tileZ, boolean span, int priority) {

    public static final Codec<StructureRule> CODEC = RecordCodecBuilder.<StructureRule>create(instance -> instance.group(ResourceLocation.CODEC.listOf().optionalFieldOf("pieces", List.of()).forGetter(StructureRule::pieces), ResourceLocation.CODEC.listOf().optionalFieldOf("structures", List.of()).forGetter(StructureRule::structures), ResourceLocation.CODEC.optionalFieldOf("tile").forGetter(StructureRule::tile), ResourceLocation.CODEC.optionalFieldOf("tile_x").forGetter(StructureRule::tileX), ResourceLocation.CODEC.optionalFieldOf("tile_z").forGetter(StructureRule::tileZ), Codec.BOOL.optionalFieldOf("span", false).forGetter(StructureRule::span), Codec.INT.optionalFieldOf("priority", 0).forGetter(StructureRule::priority)).apply(instance, StructureRule::new)).validate(StructureRule::validate);
    public static final Codec<List<StructureRule>> FILE_CODEC = RuleCodecs.listOrSingle(CODEC);

    public ResourceLocation tile(boolean xAxis) {
        if (tile.isPresent()) return tile.get();
        return xAxis ? tileX.orElseThrow() : tileZ.orElseThrow();
    }

    public boolean matchesStructure(ResourceLocation structure) {
        return structures.isEmpty() || structures.contains(structure);
    }

    private static DataResult<StructureRule> validate(StructureRule rule) {
        if (rule.pieces.isEmpty() && rule.structures.isEmpty()) {
            return DataResult.error(() -> "A structure tile rule needs pieces or structures");
        }
        if (rule.tile.isEmpty() && (rule.tileX.isEmpty() || rule.tileZ.isEmpty())) {
            return DataResult.error(() -> "A structure tile rule needs tile, or both tile_x and tile_z");
        }
        return DataResult.success(rule);
    }
}
