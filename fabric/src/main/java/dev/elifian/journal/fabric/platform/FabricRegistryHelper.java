package dev.elifian.journal.fabric.platform;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.platform.services.RegistryHelper;
import dev.elifian.journal.fabric.migration.RegistryAliases;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

public final class FabricRegistryHelper implements RegistryHelper {

    @Override
    public <T, V extends T> Supplier<V> register(Registry<T> registry, String name, Supplier<V> factory) {
        V value = Registry.register(registry, WanderersJournal.id(name), factory.get());
        return () -> value;
    }

    @Override
    public void alias(Registry<?> registry, ResourceLocation alias, ResourceLocation target) {
        RegistryAliases.add(registry, alias, target);
    }
}
