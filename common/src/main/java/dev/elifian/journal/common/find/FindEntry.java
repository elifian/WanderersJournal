package dev.elifian.journal.common.find;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.api.FindCondition;
import dev.elifian.journal.common.api.Sight;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
//#if MC >= 26.4
//$$ import net.minecraft.nbt.NbtAccounter;
//#endif

public record FindEntry(ResourceLocation id, ResourceLocation kind, Optional<String> name, Optional<String> description, List<ExtraCodecs.TagOrElementLocation> blocks, List<ResourceLocation> structures, List<ExtraCodecs.TagOrElementLocation> entities, List<FindCondition> conditions, List<Placed> picture) {

    public static final Codec<FindEntry> CODEC = RecordCodecBuilder.<FindEntry>create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(FindEntry::id),
            ResourceLocation.CODEC.fieldOf("kind").forGetter(FindEntry::kind),
            Codec.STRING.optionalFieldOf("name").forGetter(FindEntry::name),
            Codec.STRING.optionalFieldOf("description").forGetter(FindEntry::description),
            ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().optionalFieldOf("blocks", List.of()).forGetter(FindEntry::blocks),
            ResourceLocation.CODEC.listOf().optionalFieldOf("structures", List.of()).forGetter(FindEntry::structures),
            ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().optionalFieldOf("entities", List.of()).forGetter(FindEntry::entities),
            FindConditions.CODEC.listOf().optionalFieldOf("conditions", List.of()).forGetter(FindEntry::conditions),
            Placed.CODEC.listOf().optionalFieldOf("picture", List.of()).forGetter(FindEntry::picture)
    ).apply(instance, FindEntry::new)).validate(FindEntry::validate);

    public static final StreamCodec<ByteBuf, FindEntry> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    private static DataResult<FindEntry> validate(FindEntry entry) {
        return entry.place() && entry.conditions.isEmpty() ? DataResult.error(() -> "Find " + entry.id + " lists no blocks, structures, entities or conditions") : DataResult.success(entry);
    }

    public boolean place() {
        return blocks.isEmpty() && structures.isEmpty() && entities.isEmpty();
    }

    public boolean matches(BlockState state) {
        for (ExtraCodecs.TagOrElementLocation block : blocks) {
            if (block.tag() ? state.is(TagKey.create(Registries.BLOCK, block.id())) : BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(block.id())) {
                return true;
            }
        }
        return false;
    }

    public boolean matches(EntityType<?> type) {
        for (ExtraCodecs.TagOrElementLocation entity : entities) {
            if (entity.tag() ? type.builtInRegistryHolder().is(TagKey.create(Registries.ENTITY_TYPE, entity.id())) : EntityType.getKey(type).equals(entity.id())) {
                return true;
            }
        }
        return false;
    }

    public boolean allows(Sight sight) {
        return FindConditions.all(conditions, sight);
    }

    public record Placed(BlockPos pos, BlockState state) {

        static final Codec<Placed> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Placed::pos),
                BlockState.CODEC.fieldOf("state").forGetter(Placed::state)
        ).apply(instance, Placed::new));
    }
}
