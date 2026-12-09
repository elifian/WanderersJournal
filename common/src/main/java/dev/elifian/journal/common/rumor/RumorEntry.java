package dev.elifian.journal.common.rumor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.RumorTrigger;
import dev.elifian.journal.common.marker.Visibility;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public record RumorEntry(ResourceLocation id, RumorTarget target, ResourceKey<Level> dimension, int radius, ResourceLocation marker, Optional<String> label, Optional<String> source, Visibility visibility, int minDistance, Optional<Integer> maxDistance, int weight, Optional<Integer> expires, List<RumorTrigger> triggers) {

    public static final ResourceLocation MARKER = WanderersJournal.id("rumor");
    public static final int MAX_RADIUS = 4096;

    public static final Codec<RumorEntry> CODEC = RecordCodecBuilder.<RumorEntry>create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(RumorEntry::id),
            RumorTarget.CODEC.fieldOf("target").forGetter(RumorEntry::target),
            Level.RESOURCE_KEY_CODEC.optionalFieldOf("dimension", Level.OVERWORLD).forGetter(RumorEntry::dimension),
            Codec.intRange(8, MAX_RADIUS).optionalFieldOf("radius", 128).forGetter(RumorEntry::radius),
            ResourceLocation.CODEC.optionalFieldOf("marker", MARKER).forGetter(RumorEntry::marker),
            Codec.STRING.optionalFieldOf("label").forGetter(RumorEntry::label),
            Codec.STRING.optionalFieldOf("source").forGetter(RumorEntry::source),
            Visibility.CODEC.optionalFieldOf("visibility", Visibility.PRIVATE).forGetter(RumorEntry::visibility),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("min_distance", 0).forGetter(RumorEntry::minDistance),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("max_distance").forGetter(RumorEntry::maxDistance),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("weight", 1).forGetter(RumorEntry::weight),
            Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("expires").forGetter(RumorEntry::expires),
            RumorTriggers.CODEC.listOf().optionalFieldOf("triggers", List.of()).forGetter(RumorEntry::triggers)
    ).apply(instance, RumorEntry::new)).validate(RumorEntry::validate);

    private static DataResult<RumorEntry> validate(RumorEntry entry) {
        return entry.maxDistance.filter(max -> max < entry.minDistance).isPresent() ? DataResult.error(() -> "max_distance is below min_distance") : DataResult.success(entry);
    }
}
