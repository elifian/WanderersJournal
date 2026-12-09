package dev.elifian.journal.common.bestiary;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.BestiaryEntry;
import dev.elifian.journal.common.api.BestiaryTrait;
import dev.elifian.journal.common.map.rules.BiomeMatcher;
import dev.elifian.journal.common.platform.Services;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
//#if MC >= 26.1
//$$ import net.minecraft.util.random.Weighted;
//$$ import net.minecraft.util.random.WeightedList;
//$$ import net.minecraft.world.entity.EntitySpawnReason;
//#endif
//#if MC >= 26.3
//$$ import net.minecraft.world.attribute.EnvironmentAttributes;
//#endif

public final class BestiaryBuilder {

    static final int MAX_DANGER = 5;

    private static final float BOSS_HEALTH = 200.0f;
    private static final float MIN_HOSTILE_ATTACK = 2.0f;
    private static final float[] POWER_THRESHOLDS = {30.0f, 100.0f, 400.0f, 2000.0f};

    private BestiaryBuilder() {
    }

    static Map<ResourceLocation, BestiaryEntry> build(MinecraftServer server, List<BestiaryOverride> overrides) {
        RegistryAccess access = server.registryAccess();
        Registry<Biome> biomes = access.registryOrThrow(Registries.BIOME);
        Map<EntityType<?>, Set<ResourceLocation>> spawnBiomes = spawnBiomes(biomes, access.registryOrThrow(Registries.STRUCTURE));
        Map<ResourceLocation, Set<ResourceLocation>> stemBiomes = stemBiomes(access.registryOrThrow(Registries.LEVEL_STEM));
        Map<ResourceLocation, BestiaryEntry> entries = new TreeMap<>();
        Map<EntityType<? extends LivingEntity>, AttributeSupplier> suppliers = Services.PLATFORM.livingAttributes();
        for (Map.Entry<EntityType<? extends LivingEntity>, AttributeSupplier> living : suppliers.entrySet()) {
            EntityType<?> type = living.getKey();
            if (!listed(type, spawnBiomes)) continue;
            BestiaryEntry entry = describe(server, type, living.getValue(), spawnBiomes, stemBiomes);
            entries.put(entry.entity(), entry);
        }
        Set<ResourceLocation> hidden = new HashSet<>();
        for (BestiaryOverride override : overrides) {
            ResourceLocation id = override.entity().orElseThrow();
            if (override.hidden()) hidden.add(id);
            BestiaryEntry base = entries.get(id);
            if (base == null) base = describeUnlisted(server, id, suppliers, spawnBiomes, stemBiomes);
            if (base != null) entries.put(id, merge(override, base, biomes, stemBiomes));
        }
        entries.keySet().removeAll(hidden);
        return entries;
    }

    private static int danger(MobCategory category, float health, float attack) {
        if (health >= BOSS_HEALTH) return MAX_DANGER;
        boolean hostile = category == MobCategory.MONSTER;
        if (attack <= 0.0f && !hostile) return 0;
        float power = health * (hostile ? Math.max(attack, MIN_HOSTILE_ATTACK) : attack);
        int danger = 1;
        for (float threshold : POWER_THRESHOLDS) {
            if (power >= threshold) danger++;
        }
        return danger;
    }

    private static boolean listed(EntityType<?> type, Map<EntityType<?>, Set<ResourceLocation>> spawnBiomes) {
        if (!type.canSummon() || type.getCategory() == MobCategory.MISC) return false;
        return SpawnEggItem.byId(type) != null || spawnBiomes.containsKey(type);
    }

    private static Map<EntityType<?>, Set<ResourceLocation>> spawnBiomes(Registry<Biome> biomes, Registry<Structure> structures) {
        Map<EntityType<?>, Set<ResourceLocation>> spawnBiomes = new HashMap<>();
        for (Holder.Reference<Biome> biome : biomes.holders().toList()) {
            MobSpawnSettings settings = mobSettings(biome.value());
            for (MobCategory category : MobCategory.values()) {
//#if MC >= 26.1
                //$$ for (MobSpawnSettings.SpawnerData spawn : spawns(settings.getMobs(category))) {
//#else
                for (MobSpawnSettings.SpawnerData spawn : settings.getMobs(category).unwrap()) {
//#endif
                    spawnBiomes.computeIfAbsent(spawn.type, type -> new TreeSet<>()).add(biome.key().location());
                }
            }
        }
        for (Structure structure : structures) {
            for (StructureSpawnOverride override : structure.spawnOverrides().values()) {
//#if MC >= 26.1
                //$$ for (MobSpawnSettings.SpawnerData spawn : spawns(override.spawns())) {
//#else
                for (MobSpawnSettings.SpawnerData spawn : override.spawns().unwrap()) {
//#endif
                    Set<ResourceLocation> found = spawnBiomes.computeIfAbsent(spawn.type, type -> new TreeSet<>());
                    for (Holder<Biome> biome : structure.biomes()) {
                        biome.unwrapKey().ifPresent(key -> found.add(key.location()));
                    }
                }
            }
        }
        return spawnBiomes;
    }

    private static Map<ResourceLocation, Set<ResourceLocation>> stemBiomes(Registry<LevelStem> stems) {
        Map<ResourceLocation, Set<ResourceLocation>> stemBiomes = new TreeMap<>();
        for (Map.Entry<ResourceKey<LevelStem>, LevelStem> stem : stems.entrySet()) {
            Set<ResourceLocation> biomeIds = new HashSet<>();
            for (Holder<Biome> biome : stem.getValue().generator().getBiomeSource().possibleBiomes()) {
                biome.unwrapKey().ifPresent(key -> biomeIds.add(key.location()));
            }
            stemBiomes.put(stem.getKey().location(), biomeIds);
        }
        return stemBiomes;
    }

    private static BestiaryEntry describeUnlisted(MinecraftServer server, ResourceLocation id, Map<EntityType<? extends LivingEntity>, AttributeSupplier> suppliers, Map<EntityType<?>, Set<ResourceLocation>> spawnBiomes, Map<ResourceLocation, Set<ResourceLocation>> stemBiomes) {
        Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (type.isEmpty()) {
            WanderersJournal.LOGGER.warn("Bestiary file names unknown entity {}", id);
            return null;
        }
        AttributeSupplier attributes = suppliers.get(type.get());
        if (attributes == null) {
            WanderersJournal.LOGGER.warn("Bestiary file names non-living entity {}", id);
            return null;
        }
        return describe(server, type.get(), attributes, spawnBiomes, stemBiomes);
    }

    private static BestiaryEntry describe(MinecraftServer server, EntityType<?> type, AttributeSupplier attributes, Map<EntityType<?>, Set<ResourceLocation>> spawnBiomes, Map<ResourceLocation, Set<ResourceLocation>> stemBiomes) {
        ResourceLocation id = EntityType.getKey(type);
        List<ResourceLocation> biomeIds = new ArrayList<>(spawnBiomes.getOrDefault(type, Set.of()));
        float health = (float) attributes.getBaseValue(Attributes.MAX_HEALTH);
        float attack = attributes.hasAttribute(Attributes.ATTACK_DAMAGE) ? (float) attributes.getBaseValue(Attributes.ATTACK_DAMAGE) : 0.0f;
//#if MC >= 26.1
        //$$ List<ResourceLocation> drops = type.getDefaultLootTable().map(table -> LootDrops.of(server, table)).orElse(List.of());
//#else
        List<ResourceLocation> drops = LootDrops.of(server, type.getDefaultLootTable());
//#endif
        return new BestiaryEntry(id, id.toLanguageKey("bestiary"), biomeIds, dimensions(biomeIds, stemBiomes), drops, health, attack, danger(type.getCategory(), health, attack), traits(server, type), Optional.empty());
    }

    private static List<BestiaryTrait> traits(MinecraftServer server, EntityType<?> type) {
        List<BestiaryTrait> traits = new ArrayList<>();
        if (type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_SMITE)) traits.add(BestiaryTrait.SMITE);
        if (type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) traits.add(BestiaryTrait.BANE_OF_ARTHROPODS);
        if (type.builtInRegistryHolder().is(EntityTypeTags.SENSITIVE_TO_IMPALING)) traits.add(BestiaryTrait.IMPALING);
        if (type.builtInRegistryHolder().is(EntityTypeTags.INVERTED_HEALING_AND_HARM)) traits.add(BestiaryTrait.HEALING_HARMS);
//#if MC >= 26.1
        //$$ if (type.create(server.overworld(), EntitySpawnReason.LOAD) instanceof LivingEntity living && living.isSensitiveToWater()) {
//#else
        if (type.create(server.overworld()) instanceof LivingEntity living && living.isSensitiveToWater()) {
//#endif
            traits.add(BestiaryTrait.WATER);
        }
        if (type.builtInRegistryHolder().is(EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES)) traits.add(BestiaryTrait.FREEZING_HURTS);
        if (type.fireImmune()) traits.add(BestiaryTrait.FIRE_IMMUNE);
        if (type.builtInRegistryHolder().is(EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES)) traits.add(BestiaryTrait.FREEZE_IMMUNE);
        if (type.builtInRegistryHolder().is(EntityTypeTags.FALL_DAMAGE_IMMUNE)) traits.add(BestiaryTrait.FALL_IMMUNE);
        if (type.builtInRegistryHolder().is(EntityTypeTags.IGNORES_POISON_AND_REGEN)) traits.add(BestiaryTrait.POISON_IMMUNE);
        if (type.builtInRegistryHolder().is(EntityTypeTags.DEFLECTS_PROJECTILES)) traits.add(BestiaryTrait.DEFLECTS_PROJECTILES);
        return traits;
    }

    private static BestiaryEntry merge(BestiaryOverride override, BestiaryEntry base, Registry<Biome> biomes, Map<ResourceLocation, Set<ResourceLocation>> stemBiomes) {
        Optional<BestiaryOverride.Habitat> habitat = override.habitat();
        Optional<List<ResourceLocation>> biomeOverride = habitat.flatMap(BestiaryOverride.Habitat::biomes).map(matchers -> resolve(matchers, biomes));
        List<ResourceLocation> biomeIds = biomeOverride.map(listed -> combine(override.replace(), base.biomes(), listed)).orElse(base.biomes());
        List<ResourceLocation> dimensions = base.dimensions();
        if (habitat.flatMap(BestiaryOverride.Habitat::dimensions).isPresent()) {
            dimensions = combine(override.replace(), base.dimensions(), habitat.get().dimensions().get());
        } else if (biomeOverride.isPresent()) {
            dimensions = dimensions(biomeIds, stemBiomes);
        }
        List<ResourceLocation> drops = override.drops().map(listed -> combine(override.replace(), base.drops(), listed)).orElse(base.drops());
        return new BestiaryEntry(base.entity(), override.description().orElse(base.description()), biomeIds, dimensions, drops, base.health(), base.attack(), override.danger().orElse(base.danger()), base.traits(), override.category().or(base::category));
    }

    private static List<ResourceLocation> resolve(List<BiomeMatcher> matchers, Registry<Biome> biomes) {
        Set<ResourceLocation> resolved = new LinkedHashSet<>();
        for (BiomeMatcher matcher : matchers) {
            if (!matcher.tag()) {
                if (biomes.containsKey(matcher.id())) resolved.add(matcher.id());
                continue;
            }
            biomes.getTag(TagKey.create(Registries.BIOME, matcher.id())).ifPresent(tag -> {
                for (Holder<Biome> biome : tag) biome.unwrapKey().ifPresent(key -> resolved.add(key.location()));
            });
        }
        return new ArrayList<>(resolved);
    }

    private static List<ResourceLocation> combine(boolean replace, List<ResourceLocation> base, List<ResourceLocation> listed) {
        if (replace) return listed;
        Set<ResourceLocation> union = new LinkedHashSet<>(base);
        union.addAll(listed);
        return new ArrayList<>(union);
    }

    private static List<ResourceLocation> dimensions(Collection<ResourceLocation> biomeIds, Map<ResourceLocation, Set<ResourceLocation>> stemBiomes) {
        List<ResourceLocation> dimensions = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Set<ResourceLocation>> stem : stemBiomes.entrySet()) {
            if (biomeIds.stream().anyMatch(stem.getValue()::contains)) dimensions.add(stem.getKey());
        }
        return dimensions;
    }

//#if MC >= 26.1
    //$$ private static List<MobSpawnSettings.SpawnerData> spawns(WeightedList<MobSpawnSettings.SpawnerData> list) {
        //$$ return list.unwrap().stream().map(Weighted::value).toList();
    //$$ }
//#endif
//#if MC >= 26.3
//$$
    //$$ private static MobSpawnSettings mobSettings(Biome biome) {
        //$$ return Services.PLATFORM.biomeAttributes(biome).applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
    //$$ }
//#else

    private static MobSpawnSettings mobSettings(Biome biome) {
        return biome.getMobSettings();
    }
//#endif
}
