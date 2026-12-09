package dev.elifian.journal.common.map.rules;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

public record BiomeMatcher(ResourceLocation id, boolean tag) {

    public static final Codec<BiomeMatcher> CODEC = Codec.STRING.comapFlatMap(BiomeMatcher::parse, BiomeMatcher::text);

    public boolean matches(Holder<Biome> biome) {
        return tag ? biome.is(TagKey.create(Registries.BIOME, id)) : biome.is(id);
    }

    private String text() {
        return tag ? "#" + id : id.toString();
    }

    static DataResult<BiomeMatcher> parse(String text) {
        boolean tag = text.startsWith("#");
        ResourceLocation id = ResourceLocation.tryParse(tag ? text.substring(1) : text);
        if (id == null) return DataResult.error(() -> "Invalid biome id or tag: " + text);
        return DataResult.success(new BiomeMatcher(id, tag));
    }
}
