package dev.elifian.journal.common.platform.services;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/** Registers mod content under the mod namespace; call only during mod initialization. */
public interface RegistryHelper {

    /** The returned supplier resolves once the loader has filled the registry. */
    <T, V extends T> Supplier<V> register(Registry<T> registry, String name, Supplier<V> factory);

    /** Maps an old id onto an existing entry so saved stacks and components load under the new id. */
    void alias(Registry<?> registry, ResourceLocation alias, ResourceLocation target);
}
