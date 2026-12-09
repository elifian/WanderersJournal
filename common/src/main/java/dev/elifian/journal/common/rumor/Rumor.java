package dev.elifian.journal.common.rumor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.marker.Visibility;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public record Rumor(ResourceLocation id, ResourceKey<Level> dimension, int x, int z, int centerX, int centerZ, int radius, ResourceLocation marker, Optional<String> label, Optional<String> source, Visibility visibility, Optional<Long> expiresAt) {

    public static final Codec<Rumor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(Rumor::id),
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(Rumor::dimension),
            Codec.INT.fieldOf("x").forGetter(Rumor::x),
            Codec.INT.fieldOf("z").forGetter(Rumor::z),
            Codec.INT.fieldOf("center_x").forGetter(Rumor::centerX),
            Codec.INT.fieldOf("center_z").forGetter(Rumor::centerZ),
            Codec.INT.fieldOf("radius").forGetter(Rumor::radius),
            ResourceLocation.CODEC.fieldOf("marker").forGetter(Rumor::marker),
            Codec.STRING.optionalFieldOf("label").forGetter(Rumor::label),
            Codec.STRING.optionalFieldOf("source").forGetter(Rumor::source),
            Visibility.CODEC.fieldOf("visibility").forGetter(Rumor::visibility),
            Codec.LONG.optionalFieldOf("expires_at").forGetter(Rumor::expiresAt)
    ).apply(instance, Rumor::new));

    public static Component label(Optional<String> label) {
        return Component.translatable(label.orElse("rumor.wanderers_journal.unnamed"));
    }

    public boolean expired(long gameTime) {
        return expiresAt.filter(time -> gameTime >= time).isPresent();
    }

    public RumorCircle circle(UUID owner) {
        return new RumorCircle(owner, id, dimension, centerX, centerZ, radius, marker, label, source);
    }
}
