package dev.elifian.journal.common.api;

import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

/**
 * The spot and moment a find is seen: looked at through a spyglass now, or shown in a photograph when it was taken.
 * {@code dayTime} is in ticks within the day, 0 to 23999. Facts a photograph did not record are empty and fail the conditions that need them.
 */
public record Sight(ResourceLocation dimension, BlockPos pos, Optional<Holder<Biome>> biome, OptionalInt dayTime, Optional<Weather> weather) {

    /** Length of a Minecraft day in ticks. */
    public static final int DAY = 24000;

    /** The sight of {@code pos} in a loaded {@code level} at its current biome, time of day and weather. */
    public static Sight now(Level level, BlockPos pos) {
        return new Sight(level.dimension().location(), pos, Optional.of(level.getBiome(pos)), OptionalInt.of(Math.floorMod(level.getDayTime(), DAY)), Optional.of(Weather.of(level)));
    }

    /** A spot in a photograph; {@code level} is the loaded level of its dimension or null, and gives the biome where its chunk is loaded, else the camera's recorded biome is used. */
    public static Sight photographed(PhotoView view, BlockPos pos, @Nullable Level level, RegistryAccess registries) {
        if (level != null && level.isLoaded(pos)) {
            return new Sight(view.dimension(), pos, Optional.of(level.getBiome(pos)), view.dayTime(), view.weather());
        }
        Optional<Holder<Biome>> recorded = view.biome().flatMap(id -> registries.registryOrThrow(Registries.BIOME).getHolder(ResourceKey.create(Registries.BIOME, id))).map(holder -> holder);
        return new Sight(view.dimension(), pos, recorded, view.dayTime(), view.weather());
    }
}
