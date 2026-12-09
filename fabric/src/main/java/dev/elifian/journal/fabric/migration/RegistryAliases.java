package dev.elifian.journal.fabric.migration;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class RegistryAliases {

    private static final Map<ResourceKey<? extends Registry<?>>, Map<ResourceLocation, ResourceLocation>> ALIASES = new HashMap<>();

    private RegistryAliases() {
    }

    public static void add(Registry<?> registry, ResourceLocation alias, ResourceLocation target) {
        ALIASES.computeIfAbsent(registry.key(), key -> new HashMap<>()).put(alias, target);
    }

    public static @Nullable ResourceLocation target(ResourceKey<? extends Registry<?>> registry, ResourceLocation alias) {
        Map<ResourceLocation, ResourceLocation> aliases = ALIASES.get(registry);
        return aliases == null ? null : aliases.get(alias);
    }
}
