package dev.elifian.journal.common.rumor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.RumorTrigger;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

public final class RumorTriggers {

    // Types are registered by mods while codecs already read them during data parsing.
    private static final Map<ResourceLocation, MapCodec<? extends RumorTrigger>> TYPES = new ConcurrentHashMap<>();
    private static final Codec<ResourceLocation> TYPE = Codec.STRING.comapFlatMap(RumorTriggers::parseType, RumorTriggers::writeType);
    public static final Codec<RumorTrigger> CODEC = TYPE.dispatch("type", RumorTrigger::type, TYPES::get);

    static {
        register(OnAdvancement.TYPE, OnAdvancement.CODEC);
        register(OnItemUse.TYPE, OnItemUse.CODEC);
        register(OnVillagerTrade.TYPE, OnVillagerTrade.CODEC);
    }

    private RumorTriggers() {
    }

    public static void register(ResourceLocation id, MapCodec<? extends RumorTrigger> codec) {
        TYPES.put(id, codec);
    }

    private static DataResult<ResourceLocation> parseType(String text) {
        return ResourceLocation.read(text.indexOf(':') < 0 ? WanderersJournal.MOD_ID + ":" + text : text).flatMap(id -> TYPES.containsKey(id) ? DataResult.success(id) : DataResult.error(() -> "Unknown rumour trigger " + id));
    }

    private static String writeType(ResourceLocation id) {
        return id.getNamespace().equals(WanderersJournal.MOD_ID) ? id.getPath() : id.toString();
    }

    public record OnAdvancement(ResourceLocation id, float chance) implements RumorTrigger {

        static final ResourceLocation TYPE = WanderersJournal.id("advancement");
        static final MapCodec<OnAdvancement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(OnAdvancement::id),
                CHANCE.optionalFieldOf("chance", 1.0f).forGetter(OnAdvancement::chance)
        ).apply(instance, OnAdvancement::new));

        @Override
        public ResourceLocation type() {
            return TYPE;
        }
    }

    public record OnItemUse(ExtraCodecs.TagOrElementLocation item, boolean consume, float chance) implements RumorTrigger {

        static final ResourceLocation TYPE = WanderersJournal.id("item_use");
        static final MapCodec<OnItemUse> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ExtraCodecs.TAG_OR_ELEMENT_ID.fieldOf("item").forGetter(OnItemUse::item),
                Codec.BOOL.optionalFieldOf("consume", false).forGetter(OnItemUse::consume),
                CHANCE.optionalFieldOf("chance", 1.0f).forGetter(OnItemUse::chance)
        ).apply(instance, OnItemUse::new));

        public boolean matches(ItemStack stack) {
            return item.tag() ? stack.is(TagKey.create(Registries.ITEM, item.id())) : stack.getItemHolder().is(item.id());
        }

        @Override
        public ResourceLocation type() {
            return TYPE;
        }
    }

    public record OnVillagerTrade(Optional<ResourceLocation> profession, Optional<ExtraCodecs.TagOrElementLocation> entity, float chance) implements RumorTrigger {

        static final ResourceLocation TYPE = WanderersJournal.id("villager_trade");
        static final MapCodec<OnVillagerTrade> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("profession").forGetter(OnVillagerTrade::profession),
                ExtraCodecs.TAG_OR_ELEMENT_ID.optionalFieldOf("entity").forGetter(OnVillagerTrade::entity),
                CHANCE.optionalFieldOf("chance", 1.0f).forGetter(OnVillagerTrade::chance)
        ).apply(instance, OnVillagerTrade::new));

        public boolean matches(EntityType<?> type, Optional<ResourceLocation> traderProfession) {
            if (profession.isPresent() && !profession.equals(traderProfession)) return false;
            return entity.map(listed -> listed.tag() ? type.builtInRegistryHolder().is(TagKey.create(Registries.ENTITY_TYPE, listed.id())) : type.builtInRegistryHolder().is(listed.id())).orElse(true);
        }

        @Override
        public ResourceLocation type() {
            return TYPE;
        }
    }
}
