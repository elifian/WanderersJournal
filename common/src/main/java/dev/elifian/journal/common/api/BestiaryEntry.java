package dev.elifian.journal.common.api;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** The merged bestiary data of one entity type: derived from the game, then overridden by datapacks. {@code description} is a translation key. */
public record BestiaryEntry(ResourceLocation entity, String description, List<ResourceLocation> biomes, List<ResourceLocation> dimensions, List<ResourceLocation> drops, float health, float attack, int danger, List<BestiaryTrait> traits, Optional<ResourceLocation> category) {

    private static final StreamCodec<ByteBuf, List<ResourceLocation>> IDS = ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final StreamCodec<ByteBuf, List<BestiaryTrait>> TRAITS = BestiaryTrait.STREAM_CODEC.apply(ByteBufCodecs.list());
    private static final StreamCodec<ByteBuf, Optional<ResourceLocation>> CATEGORY = ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC);

    public static final StreamCodec<ByteBuf, BestiaryEntry> STREAM_CODEC = StreamCodec.of(BestiaryEntry::write, BestiaryEntry::read);

    private static void write(ByteBuf buffer, BestiaryEntry entry) {
        ResourceLocation.STREAM_CODEC.encode(buffer, entry.entity);
        ByteBufCodecs.STRING_UTF8.encode(buffer, entry.description);
        IDS.encode(buffer, entry.biomes);
        IDS.encode(buffer, entry.dimensions);
        IDS.encode(buffer, entry.drops);
        ByteBufCodecs.FLOAT.encode(buffer, entry.health);
        ByteBufCodecs.FLOAT.encode(buffer, entry.attack);
        ByteBufCodecs.VAR_INT.encode(buffer, entry.danger);
        TRAITS.encode(buffer, entry.traits);
        CATEGORY.encode(buffer, entry.category);
    }

    private static BestiaryEntry read(ByteBuf buffer) {
        ResourceLocation entity = ResourceLocation.STREAM_CODEC.decode(buffer);
        String description = ByteBufCodecs.STRING_UTF8.decode(buffer);
        List<ResourceLocation> biomes = IDS.decode(buffer);
        List<ResourceLocation> dimensions = IDS.decode(buffer);
        List<ResourceLocation> drops = IDS.decode(buffer);
        float health = ByteBufCodecs.FLOAT.decode(buffer);
        float attack = ByteBufCodecs.FLOAT.decode(buffer);
        int danger = ByteBufCodecs.VAR_INT.decode(buffer);
        List<BestiaryTrait> traits = TRAITS.decode(buffer);
        Optional<ResourceLocation> category = CATEGORY.decode(buffer);
        return new BestiaryEntry(entity, description, biomes, dimensions, drops, health, attack, danger, traits, category);
    }
}
