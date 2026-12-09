package dev.elifian.journal.common.find;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.FindCondition;
import dev.elifian.journal.common.api.Sight;
import dev.elifian.journal.common.api.Weather;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.biome.Biome;

public final class FindConditions {

    // Types are registered by mods while codecs already read them during data parsing.
    private static final Map<ResourceLocation, MapCodec<? extends FindCondition>> TYPES = new ConcurrentHashMap<>();
    private static final Codec<ResourceLocation> TYPE = Codec.STRING.comapFlatMap(FindConditions::parseType, FindConditions::writeType);
    public static final Codec<FindCondition> CODEC = TYPE.dispatch("type", FindCondition::type, TYPES::get);
    private static final Codec<List<FindCondition>> NESTED = Codec.lazyInitialized(() -> CODEC.listOf());

    static {
        register(InBiome.TYPE, InBiome.CODEC);
        register(InDimension.TYPE, InDimension.CODEC);
        register(AtTime.TYPE, AtTime.CODEC);
        register(InWeather.TYPE, InWeather.CODEC);
        register(AtHeight.TYPE, AtHeight.CODEC);
        register(AnyOf.TYPE, AnyOf.CODEC);
        register(NoneOf.TYPE, NoneOf.CODEC);
    }

    private FindConditions() {
    }

    public static void register(ResourceLocation id, MapCodec<? extends FindCondition> codec) {
        TYPES.put(id, codec);
    }

    public static boolean all(List<FindCondition> conditions, Sight sight) {
        for (FindCondition condition : conditions) if (!condition.test(sight)) return false;
        return true;
    }

    private static DataResult<ResourceLocation> parseType(String text) {
        return ResourceLocation.read(text.indexOf(':') < 0 ? WanderersJournal.MOD_ID + ":" + text : text).flatMap(id -> TYPES.containsKey(id) ? DataResult.success(id) : DataResult.error(() -> "Unknown find condition " + id));
    }

    private static String writeType(ResourceLocation id) {
        return id.getNamespace().equals(WanderersJournal.MOD_ID) ? id.getPath() : id.toString();
    }

    public record InBiome(List<ExtraCodecs.TagOrElementLocation> biomes) implements FindCondition {

        static final ResourceLocation TYPE = WanderersJournal.id("biome");
        static final MapCodec<InBiome> CODEC = ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().fieldOf("biomes").xmap(InBiome::new, InBiome::biomes);

        @Override
        public ResourceLocation type() {
            return TYPE;
        }

        @Override
        public boolean test(Sight sight) {
            return sight.biome().filter(this::matches).isPresent();
        }

        private boolean matches(Holder<Biome> biome) {
            for (ExtraCodecs.TagOrElementLocation listed : biomes) {
                if (listed.tag() ? biome.is(TagKey.create(Registries.BIOME, listed.id())) : biome.is(listed.id())) {
                    return true;
                }
            }
            return false;
        }
    }

    public record InDimension(List<ResourceLocation> dimensions) implements FindCondition {

        static final ResourceLocation TYPE = WanderersJournal.id("dimension");
        static final MapCodec<InDimension> CODEC = ResourceLocation.CODEC.listOf().fieldOf("dimensions").xmap(InDimension::new, InDimension::dimensions);

        @Override
        public ResourceLocation type() {
            return TYPE;
        }

        @Override
        public boolean test(Sight sight) {
            return dimensions.contains(sight.dimension());
        }
    }

    public record AtTime(int from, int to) implements FindCondition {

        static final ResourceLocation TYPE = WanderersJournal.id("time");
        static final MapCodec<AtTime> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.intRange(0, Sight.DAY).fieldOf("from").forGetter(AtTime::from),
                Codec.intRange(0, Sight.DAY).fieldOf("to").forGetter(AtTime::to)
        ).apply(instance, AtTime::new));

        @Override
        public ResourceLocation type() {
            return TYPE;
        }

        @Override
        public boolean test(Sight sight) {
            if (sight.dayTime().isEmpty()) return false;
            int time = sight.dayTime().getAsInt();
            return from <= to ? time >= from && time < to : time >= from || time < to;
        }
    }

    public record InWeather(List<Weather> weather) implements FindCondition {

        static final ResourceLocation TYPE = WanderersJournal.id("weather");
        static final MapCodec<InWeather> CODEC = Weather.CODEC.listOf().fieldOf("weather").xmap(InWeather::new, InWeather::weather);

        @Override
        public ResourceLocation type() {
            return TYPE;
        }

        @Override
        public boolean test(Sight sight) {
            return sight.weather().filter(weather::contains).isPresent();
        }
    }

    public record AtHeight(int min, int max) implements FindCondition {

        static final ResourceLocation TYPE = WanderersJournal.id("height");
        static final MapCodec<AtHeight> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.optionalFieldOf("min", Integer.MIN_VALUE).forGetter(AtHeight::min),
                Codec.INT.optionalFieldOf("max", Integer.MAX_VALUE).forGetter(AtHeight::max)
        ).apply(instance, AtHeight::new));

        @Override
        public ResourceLocation type() {
            return TYPE;
        }

        @Override
        public boolean test(Sight sight) {
            return sight.pos().getY() >= min && sight.pos().getY() <= max;
        }
    }

    public record AnyOf(List<FindCondition> conditions) implements FindCondition {

        static final ResourceLocation TYPE = WanderersJournal.id("any_of");
        static final MapCodec<AnyOf> CODEC = NESTED.fieldOf("conditions").xmap(AnyOf::new, AnyOf::conditions);

        @Override
        public ResourceLocation type() {
            return TYPE;
        }

        @Override
        public boolean test(Sight sight) {
            for (FindCondition condition : conditions) if (condition.test(sight)) return true;
            return false;
        }
    }

    public record NoneOf(List<FindCondition> conditions) implements FindCondition {

        static final ResourceLocation TYPE = WanderersJournal.id("none_of");
        static final MapCodec<NoneOf> CODEC = NESTED.fieldOf("conditions").xmap(NoneOf::new, NoneOf::conditions);

        @Override
        public ResourceLocation type() {
            return TYPE;
        }

        @Override
        public boolean test(Sight sight) {
            for (FindCondition condition : conditions) if (condition.test(sight)) return false;
            return true;
        }
    }
}
