package dev.elifian.journal.common.map.rules;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public record BiomeTile(ResourceLocation tile, @Nullable ResourceLocation hills, @Nullable ResourceLocation peaks) {

    public static BiomeTile plain(ResourceLocation tile) {
        return new BiomeTile(tile, null, null);
    }

    public ResourceLocation hillsTile() {
        return hills != null ? hills : tile;
    }

    public ResourceLocation peaksTile() {
        return peaks != null ? peaks : hillsTile();
    }
}
