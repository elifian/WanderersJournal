package dev.elifian.journal.neoforge.platform;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.platform.services.RegistryHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Entries collected during mod construction are written by {@link #register(RegisterEvent)} on the mod bus. */
public final class NeoForgeRegistryHelper implements RegistryHelper {

    private static final List<Consumer<RegisterEvent>> ENTRIES = new ArrayList<>();

    public static void register(RegisterEvent event) {
        for (Consumer<RegisterEvent> entry : ENTRIES) entry.accept(event);
    }

    @Override
    public <T, V extends T> Supplier<V> register(Registry<T> registry, String name, Supplier<V> factory) {
        ResourceLocation id = WanderersJournal.id(name);
        ENTRIES.add(event -> event.register(registry.key(), id, factory::get));
        return DeferredHolder.create(registry.key(), id);
    }

    @Override
    public void alias(Registry<?> registry, ResourceLocation alias, ResourceLocation target) {
        registry.addAlias(alias, target);
    }
}
