package dev.elifian.journal.common.api;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * The camera of a photograph: dimension, eye position, rotation and vertical field of view in degrees, the structures it stood in and the entity types in frame.
 * Biome, time of day in ticks and weather are those at the camera when the source recorded them.
 */
public record PhotoView(ResourceLocation dimension, Vec3 position, float pitch, float yaw, float fov, List<ResourceLocation> structures, List<ResourceLocation> entities, Optional<ResourceLocation> biome, OptionalInt dayTime, Optional<Weather> weather) {
}
