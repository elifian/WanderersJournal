package dev.elifian.journal.common.rumor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;

public sealed interface RumorTarget {

    Codec<RumorTarget> CODEC = Kind.CODEC.dispatch("type", RumorTarget::kind, Kind::codec);

    Kind kind();

    record OfStructure(ExtraCodecs.TagOrElementLocation id) implements RumorTarget {

        private static final MapCodec<OfStructure> CODEC = ExtraCodecs.TAG_OR_ELEMENT_ID.fieldOf("id").xmap(OfStructure::new, OfStructure::id);

        @Override
        public Kind kind() {
            return Kind.STRUCTURE;
        }
    }

    record OfBiome(ExtraCodecs.TagOrElementLocation id) implements RumorTarget {

        private static final MapCodec<OfBiome> CODEC = ExtraCodecs.TAG_OR_ELEMENT_ID.fieldOf("id").xmap(OfBiome::new, OfBiome::id);

        public boolean matches(Holder<Biome> biome) {
            return id.tag() ? biome.is(TagKey.create(Registries.BIOME, id.id())) : biome.is(id.id());
        }

        @Override
        public Kind kind() {
            return Kind.BIOME;
        }
    }

    record AtPositions(List<ColumnPos> positions) implements RumorTarget {

        private static final Codec<ColumnPos> POSITION = Codec.INT.listOf().comapFlatMap(AtPositions::position,
                position -> List.of(position.x(), position.z()));
        private static final MapCodec<AtPositions> CODEC = ExtraCodecs.nonEmptyList(POSITION.listOf()).fieldOf("positions").xmap(AtPositions::new, AtPositions::positions);

        private static DataResult<ColumnPos> position(List<Integer> coordinates) {
            return coordinates.size() == 2 ? DataResult.success(new ColumnPos(coordinates.get(0), coordinates.get(1))) : DataResult.error(() -> "a position is [x, z], not " + coordinates);
        }

        @Override
        public Kind kind() {
            return Kind.POSITIONS;
        }
    }

    enum Kind implements StringRepresentable {
        STRUCTURE("structure", OfStructure.CODEC),
        BIOME("biome", OfBiome.CODEC),
        POSITIONS("positions", AtPositions.CODEC);

        private static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        private final String name;
        private final MapCodec<? extends RumorTarget> codec;

        Kind(String name, MapCodec<? extends RumorTarget> codec) {
            this.name = name;
            this.codec = codec;
        }

        private MapCodec<? extends RumorTarget> codec() {
            return codec;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
