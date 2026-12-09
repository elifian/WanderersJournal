package dev.elifian.journal.common.network.s2c;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record CatalogPhoto(ResourceLocation id, ItemStack stack) {

    public static final StreamCodec<RegistryFriendlyByteBuf, CatalogPhoto> STREAM_CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, CatalogPhoto::id, ItemStack.STREAM_CODEC, CatalogPhoto::stack, CatalogPhoto::new);

    public static List<CatalogPhoto> of(Map<ResourceLocation, ItemStack> attached) {
        List<CatalogPhoto> photos = new ArrayList<>(attached.size());
        attached.forEach((id, stack) -> photos.add(new CatalogPhoto(id, stack)));
        return photos;
    }
}
