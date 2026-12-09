package dev.elifian.journal.common.bestiary;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.map.rules.BiomeMatcher;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

public record BestiaryOverride(Optional<ResourceLocation> entity, boolean hidden, boolean replace, Optional<String> description, Optional<Habitat> habitat, Optional<List<ResourceLocation>> drops, Optional<Integer> danger, Optional<ResourceLocation> category) {

    public static final Codec<BestiaryOverride> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("entity").forGetter(BestiaryOverride::entity),
            Codec.BOOL.optionalFieldOf("hidden", false).forGetter(BestiaryOverride::hidden),
            Codec.BOOL.optionalFieldOf("replace", false).forGetter(BestiaryOverride::replace),
            Codec.STRING.optionalFieldOf("description").forGetter(BestiaryOverride::description),
            Habitat.CODEC.optionalFieldOf("habitat").forGetter(BestiaryOverride::habitat),
            ResourceLocation.CODEC.listOf().optionalFieldOf("drops").forGetter(BestiaryOverride::drops),
            Codec.intRange(0, BestiaryBuilder.MAX_DANGER).optionalFieldOf("danger").forGetter(BestiaryOverride::danger),
            ResourceLocation.CODEC.optionalFieldOf("category").forGetter(BestiaryOverride::category))
            .apply(instance, BestiaryOverride::new));

    public record Habitat(Optional<List<BiomeMatcher>> biomes, Optional<List<ResourceLocation>> dimensions) {

        public static final Codec<Habitat> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BiomeMatcher.CODEC.listOf().optionalFieldOf("biomes").forGetter(Habitat::biomes),
                ResourceLocation.CODEC.listOf().optionalFieldOf("dimensions").forGetter(Habitat::dimensions))
                .apply(instance, Habitat::new));
    }
}
