package dev.elifian.journal.common.api;

import java.util.Set;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Blocks and block tags a block marker rule looks at; a block change outside them never reaches the rule. */
public record BlockFilter(Set<Block> blocks, Set<TagKey<Block>> tags) {

    public BlockFilter {
        blocks = Set.copyOf(blocks);
        tags = Set.copyOf(tags);
    }

    public static BlockFilter of(Block... blocks) {
        return new BlockFilter(Set.of(blocks), Set.of());
    }

    public static BlockFilter of(TagKey<Block> tag) {
        return new BlockFilter(Set.of(), Set.of(tag));
    }

    /** Whether the state is one of the blocks or carries one of the tags. */
    public boolean test(BlockState state) {
        if (blocks.contains(state.getBlock())) return true;
        for (TagKey<Block> tag : tags) if (state.is(tag)) return true;
        return false;
    }
}
