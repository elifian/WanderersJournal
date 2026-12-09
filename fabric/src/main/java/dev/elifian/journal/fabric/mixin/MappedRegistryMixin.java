package dev.elifian.journal.fabric.mixin;

import dev.elifian.journal.fabric.migration.RegistryAliases;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MappedRegistry.class)
abstract class MappedRegistryMixin<T> {

    @Shadow
    @Final
    private Map<ResourceLocation, Holder.Reference<T>> byLocation;

    @Shadow
    public abstract ResourceKey<? extends Registry<T>> key();

    @ModifyVariable(method = {"get(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/Object;", "getHolder(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"}, at = @At("HEAD"), argsOnly = true)
    private ResourceLocation wanderersJournal$aliasId(ResourceLocation id) {
        return wanderersJournal$resolve(id);
    }

    @ModifyVariable(method = {"get(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;", "getHolder(Lnet/minecraft/resources/ResourceKey;)Ljava/util/Optional;"}, at = @At("HEAD"), argsOnly = true)
    private ResourceKey<T> wanderersJournal$aliasKey(ResourceKey<T> key) {
        ResourceLocation id = wanderersJournal$resolve(key.location());
        return id == key.location() ? key : ResourceKey.create(key(), id);
    }

    @Unique
    private ResourceLocation wanderersJournal$resolve(ResourceLocation id) {
        ResourceLocation target = RegistryAliases.target(key(), id);
        return target == null || byLocation.containsKey(id) ? id : target;
    }
}
