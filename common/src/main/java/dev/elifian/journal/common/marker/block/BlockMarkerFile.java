package dev.elifian.journal.common.marker.block;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.api.BlockFilter;
import dev.elifian.journal.common.api.BlockMarkerRule;
import dev.elifian.journal.common.api.BlockMarkerSpec;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.Visibility;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Nameable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

record BlockMarkerFile(BlockFilter blocks, Map<String, String> properties, ResourceLocation marker, String label, LabelSource labelFrom, Optional<Visibility> visibility, Owner owner) implements BlockMarkerRule {

    private static final Codec<Either<TagKey<Block>, Block>> BLOCK = Codec.either(TagKey.hashedCodec(Registries.BLOCK), BuiltInRegistries.BLOCK.byNameCodec());
    private static final Codec<BlockFilter> BLOCKS = Codec.withAlternative(BLOCK.listOf(), BLOCK.xmap(entry -> List.of(entry), List::getFirst)).xmap(BlockMarkerFile::filter, BlockMarkerFile::entries);

    static final Codec<BlockMarkerFile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BLOCKS.fieldOf("block").forGetter(BlockMarkerFile::blocks),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("properties", Map.of()).forGetter(BlockMarkerFile::properties),
            ResourceLocation.CODEC.fieldOf("marker").forGetter(BlockMarkerFile::marker),
            Codec.string(0, Marker.MAX_LABEL).optionalFieldOf("label", "").forGetter(BlockMarkerFile::label),
            LabelSource.CODEC.optionalFieldOf("label_from", LabelSource.NONE).forGetter(BlockMarkerFile::labelFrom),
            Visibility.CODEC.optionalFieldOf("visibility").forGetter(BlockMarkerFile::visibility),
            Owner.CODEC.optionalFieldOf("owner", Owner.SERVER).forGetter(BlockMarkerFile::owner)
    ).apply(instance, BlockMarkerFile::new));

    private static BlockFilter filter(List<Either<TagKey<Block>, Block>> entries) {
        Set<Block> blocks = new HashSet<>();
        Set<TagKey<Block>> tags = new HashSet<>();
        for (Either<TagKey<Block>, Block> entry : entries) entry.ifLeft(tags::add).ifRight(blocks::add);
        return new BlockFilter(blocks, tags);
    }

    private static List<Either<TagKey<Block>, Block>> entries(BlockFilter filter) {
        List<Either<TagKey<Block>, Block>> entries = new ArrayList<>();
        for (TagKey<Block> tag : filter.tags()) entries.add(Either.left(tag));
        for (Block block : filter.blocks()) entries.add(Either.right(block));
        return entries;
    }

    @Override
    public @Nullable BlockMarkerSpec match(ServerLevel level, BlockPos pos, BlockState state, @Nullable LivingEntity placer) {
        if (owner == Owner.PLACER_ONLY && placer == null) return null;
        for (Map.Entry<String, String> property : properties.entrySet()) {
            if (!property.getValue().equals(value(state, property.getKey()))) return null;
        }
        return new BlockMarkerSpec(marker, label(level, pos, state), visibility.orElse(null), owner != Owner.SERVER);
    }

    private static @Nullable String value(BlockState state, String name) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
        return property == null ? null : valueName(state, property);
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private String label(ServerLevel level, BlockPos pos, BlockState state) {
        return switch (labelFrom) {
            case NONE -> label;
            case BLOCK_NAME -> Marker.translatedLabel(state.getBlock().getDescriptionId(), state.getBlock().getName().getString());
            case CUSTOM_NAME -> level.getBlockEntity(pos) instanceof Nameable named && named.getCustomName() != null ? named.getCustomName().getString() : label;
        };
    }

    enum LabelSource implements StringRepresentable {
        NONE("none"),
        BLOCK_NAME("block_name"),
        CUSTOM_NAME("custom_name");

        private static final Codec<LabelSource> CODEC = StringRepresentable.fromEnum(LabelSource::values);

        private final String name;

        LabelSource(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    enum Owner implements StringRepresentable {
        SERVER("server"),
        PLACER("placer"),
        PLACER_ONLY("placer_only");

        private static final Codec<Owner> CODEC = StringRepresentable.fromEnum(Owner::values);

        private final String name;

        Owner(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
