package dev.elifian.journal.common.map.rules;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.levelgen.structure.Structure;

/** {@code pieceWords} match words of a jigsaw template's file name and folder, split at {@code /}, {@code _} and {@code -}. */
public record StructureRule(List<ResourceLocation> pieces, List<String> pieceWords, List<ExtraCodecs.TagOrElementLocation> structures, Optional<ResourceLocation> tile, Optional<ResourceLocation> tileX, Optional<ResourceLocation> tileZ, boolean span, int priority) {

    public static final Codec<StructureRule> CODEC = RecordCodecBuilder.<StructureRule>create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().optionalFieldOf("pieces", List.of()).forGetter(StructureRule::pieces),
            Codec.STRING.listOf().optionalFieldOf("piece_words", List.of()).forGetter(StructureRule::pieceWords),
            ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().optionalFieldOf("structures", List.of()).forGetter(StructureRule::structures),
            ResourceLocation.CODEC.optionalFieldOf("tile").forGetter(StructureRule::tile),
            ResourceLocation.CODEC.optionalFieldOf("tile_x").forGetter(StructureRule::tileX),
            ResourceLocation.CODEC.optionalFieldOf("tile_z").forGetter(StructureRule::tileZ),
            Codec.BOOL.optionalFieldOf("span", false).forGetter(StructureRule::span),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(StructureRule::priority)
    ).apply(instance, StructureRule::new)).validate(StructureRule::validate);
    public static final Codec<List<StructureRule>> FILE_CODEC = RuleCodecs.listOrSingle(CODEC);

    public ResourceLocation tile(boolean xAxis) {
        if (tile.isPresent()) return tile.get();
        return xAxis ? tileX.orElseThrow() : tileZ.orElseThrow();
    }

    public boolean matchesStructure(Holder<Structure> structure) {
        if (structures.isEmpty()) return true;
        for (ExtraCodecs.TagOrElementLocation listed : structures) {
            if (listed.tag() ? structure.is(TagKey.create(Registries.STRUCTURE, listed.id())) : structure.is(listed.id())) return true;
        }
        return false;
    }

    private static DataResult<StructureRule> validate(StructureRule rule) {
        if (rule.pieces.isEmpty() && rule.pieceWords.isEmpty() && rule.structures.isEmpty()) {
            return DataResult.error(() -> "A structure tile rule needs pieces, piece_words or structures");
        }
        if (rule.tile.isEmpty() && (rule.tileX.isEmpty() || rule.tileZ.isEmpty())) {
            return DataResult.error(() -> "A structure tile rule needs tile, or both tile_x and tile_z");
        }
        return DataResult.success(rule);
    }
}
