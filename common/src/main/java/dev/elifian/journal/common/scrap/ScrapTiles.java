package dev.elifian.journal.common.scrap;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

public record ScrapTiles(List<ResourceLocation> palette, short[] tiles) {
}
