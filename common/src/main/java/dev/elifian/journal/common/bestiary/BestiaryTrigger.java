package dev.elifian.journal.common.bestiary;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.platform.Services;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
//#if MC >= 26.3
//$$ import net.minecraft.advancements.predicates.MinMaxBounds;
//$$ import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
//$$ import net.minecraft.core.Holder;
//$$ import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
//#elseif MC >= 26.2
//$$ import net.minecraft.advancements.predicates.ContextAwarePredicate;
//$$ import net.minecraft.advancements.predicates.MinMaxBounds;
//$$ import net.minecraft.advancements.predicates.entity.EntityPredicate;
//$$ import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
//#else
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
//#endif

public final class BestiaryTrigger extends SimpleCriterionTrigger<BestiaryTrigger.Instance> {

    public static final BestiaryTrigger DISCOVERED = new BestiaryTrigger();

    private BestiaryTrigger() {
    }

    public static void register() {
        Services.REGISTRY.register(BuiltInRegistries.TRIGGER_TYPES, "bestiary_discovered", () -> DISCOVERED);
    }

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    void trigger(ServerPlayer player, EntityType<?> type, int discovered) {
        trigger(player, instance -> instance.matches(type, discovered));
    }

//#if MC >= 26.3
    //$$ public record Instance(Optional<Holder<LootItemCondition>> player, Optional<HolderSet<EntityType<?>>> entity, MinMaxBounds.Ints discovered) implements SimpleCriterionTrigger.SimpleInstance {
//#else
    public record Instance(Optional<ContextAwarePredicate> player, Optional<HolderSet<EntityType<?>>> entity, MinMaxBounds.Ints discovered) implements SimpleCriterionTrigger.SimpleInstance {
//#endif

//#if MC >= 26.3
        //$$ private static final Codec<Holder<LootItemCondition>> PLAYER = LootItemCondition.CODEC;
//#else
        private static final Codec<ContextAwarePredicate> PLAYER = EntityPredicate.ADVANCEMENT_CODEC;
//#endif

        static final Codec<Instance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                PLAYER.optionalFieldOf("player").forGetter(Instance::player),
                RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE).optionalFieldOf("entity").forGetter(Instance::entity),
                MinMaxBounds.Ints.CODEC.optionalFieldOf("discovered", MinMaxBounds.Ints.ANY).forGetter(Instance::discovered)
        ).apply(instance, Instance::new));

        private boolean matches(EntityType<?> type, int count) {
            return discovered.matches(count) && entity.map(types -> types.contains(BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type))).orElse(true);
        }
    }
}
