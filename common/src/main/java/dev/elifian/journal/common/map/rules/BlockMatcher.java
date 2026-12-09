package dev.elifian.journal.common.map.rules;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public record BlockMatcher(@Nullable TagKey<Block> tag, @Nullable Block block) {

    public static final Codec<BlockMatcher> CODEC = Codec.STRING.xmap(BlockMatcher::parse, BlockMatcher::text);

    private static final BlockMatcher NEVER = new BlockMatcher(null, null);

    public boolean matches(BlockState state) {
        if (tag != null) return state.is(tag);
        return block != null && state.is(block);
    }

    private String text() {
        if (tag != null) return "#" + tag.location();
        return block == null ? "" : BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    private static BlockMatcher parse(String text) {
        boolean tag = text.startsWith("#");
        ResourceLocation id = ResourceLocation.tryParse(tag ? text.substring(1) : text);
        if (id == null) return NEVER;
        if (tag) return new BlockMatcher(TagKey.create(Registries.BLOCK, id), null);
        return BuiltInRegistries.BLOCK.getOptional(id).map(block -> new BlockMatcher(null, block)).orElse(NEVER);
    }
}
