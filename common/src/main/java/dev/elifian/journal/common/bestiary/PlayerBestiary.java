package dev.elifian.journal.common.bestiary;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class PlayerBestiary {

    static final Codec<PlayerBestiary> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().fieldOf("discovered").forGetter(player -> List.copyOf(player.discovered)),
            Codec.unboundedMap(ResourceLocation.CODEC, ItemStack.CODEC).fieldOf("photos").forGetter(player -> player.photos),
            Codec.unboundedMap(ResourceLocation.CODEC, CompoundTag.CODEC).optionalFieldOf("looks", Map.of()).forGetter(player -> player.looks))
            .apply(instance, PlayerBestiary::new));

    final Set<ResourceLocation> discovered = new LinkedHashSet<>();
    final Map<ResourceLocation, ItemStack> photos = new HashMap<>();
    final Map<ResourceLocation, CompoundTag> looks = new HashMap<>();

    PlayerBestiary() {
    }

    private PlayerBestiary(List<ResourceLocation> discovered, Map<ResourceLocation, ItemStack> photos, Map<ResourceLocation, CompoundTag> looks) {
        this.discovered.addAll(discovered);
        this.photos.putAll(photos);
        this.looks.putAll(looks);
    }
}
