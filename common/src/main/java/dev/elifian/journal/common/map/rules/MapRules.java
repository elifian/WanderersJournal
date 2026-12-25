package dev.elifian.journal.common.map.rules;

import dev.elifian.journal.common.WanderersJournal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

public final class MapRules {

    public static final MapRules EMPTY = new MapRules(List.of(), List.of(), List.of());
    /** Vote weight of a column in an ocean or river biome; its water is the biome's own. */
    public static final int WATER_WEIGHT = 4;
    /** Vote weight of a column in a beach or shore biome; its water is the sea along it. */
    public static final int SHORE_WEIGHT = 3;
    private static final int LAND_WEIGHT = 1;
    // Pack-extensible additions to the vanilla tags, which stay checked in code because a vanilla server never sends these.
    private static final TagKey<Biome> WATER_BIOMES = TagKey.create(Registries.BIOME, WanderersJournal.id("water"));
    private static final TagKey<Biome> SHORE_BIOMES = TagKey.create(Registries.BIOME, WanderersJournal.id("shore"));

    // Swapped whole by MapRulesListener on reload; the rules themselves are never mutated.
    private static volatile MapRules current = EMPTY;

    private final List<BiomeRule> biomes;
    private final List<TileTrigger> triggers;
    private final List<StructureRule> structures;
    private final Map<ResourceLocation, List<StructureRule>> structuresByPiece = new HashMap<>();
    private final Map<String, List<StructureRule>> structuresByPieceWord = new HashMap<>();
    private final List<StructureRule> structuresWithoutPieces = new ArrayList<>();
    private final Map<ResourceKey<Biome>, Resolved> resolved = new HashMap<>();

    public MapRules(List<BiomeRule> biomes, List<TileTrigger> triggers, List<StructureRule> structures) {
        this.biomes = biomes;
        this.triggers = triggers.stream().sorted(Comparator.comparingInt(TileTrigger::priority).reversed()).toList();
        this.structures = structures;
        for (StructureRule rule : structures) {
            if (rule.pieces().isEmpty() && rule.pieceWords().isEmpty()) structuresWithoutPieces.add(rule);
            for (ResourceLocation piece : rule.pieces()) {
                structuresByPiece.computeIfAbsent(piece, key -> new ArrayList<>()).add(rule);
            }
            for (String word : rule.pieceWords()) {
                structuresByPieceWord.computeIfAbsent(word, key -> new ArrayList<>()).add(rule);
            }
        }
    }

    public record Resolved(BiomeTile tile, int weight) {
    }

    public static MapRules current() {
        return current;
    }

    public static void set(MapRules rules) {
        current = rules;
    }

    public List<TileTrigger> triggers() {
        return triggers;
    }

    public boolean hasStructures() {
        return !structures.isEmpty();
    }

    public List<StructureRule> structures() {
        return structures;
    }

    public List<StructureRule> structuresForPiece(@Nullable ResourceLocation piece) {
        List<StructureRule> rules = piece == null ? null : structuresByPiece.get(piece);
        return rules == null ? List.of() : rules;
    }

    public List<StructureRule> structuresForPieceWord(String word) {
        return structuresByPieceWord.getOrDefault(word, List.of());
    }

    public List<StructureRule> structuresWithoutPieces() {
        return structuresWithoutPieces;
    }

    public @Nullable Resolved biome(Holder<Biome> biome) {
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        if (key == null) return resolve(biome);
        Resolved cached = resolved.get(key);
        if (cached == null && !resolved.containsKey(key)) {
            cached = resolve(biome);
            resolved.put(key, cached);
        }
        return cached;
    }

    private @Nullable Resolved resolve(Holder<Biome> biome) {
        BiomeRule best = null;
        int bestScore = Integer.MIN_VALUE;
        for (BiomeRule rule : biomes) {
            for (BiomeMatcher matcher : rule.biomes()) {
                int score = rule.priority() * 2 + (matcher.tag() ? 0 : 1);
                if (score >= bestScore && matcher.matches(biome)) {
                    best = rule;
                    bestScore = score;
                }
            }
        }
        if (best == null) return null;
        return new Resolved(best.choice(), weight(biome));
    }

    private static int weight(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || biome.is(WATER_BIOMES)) return WATER_WEIGHT;
        if (biome.is(BiomeTags.IS_BEACH) || biome.is(SHORE_BIOMES)) return SHORE_WEIGHT;
        return LAND_WEIGHT;
    }
}
