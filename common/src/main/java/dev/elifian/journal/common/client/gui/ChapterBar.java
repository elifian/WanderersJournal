package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.catalog.ChapterHatches;
import dev.elifian.journal.common.client.catalog.ChapterStyle;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

final class ChapterBar {

    private static final int EDGE_OPACITY = 3;

    private static Set<ResourceLocation> customSource = Set.of();
    private static List<ResourceLocation> custom = List.of();

    private ChapterBar() {
    }

    static void fill(GuiGraphics graphics, int x, int y, int inner, int height, int found, int total, int index, ResourceLocation chapter, @Nullable ResourceLocation dimension) {
        int width = found == 0 ? 0 : Math.max(1, inner * found / Math.max(1, total));
        if (width <= 0 || height <= 0) return;
        if (ClientSettings.CHAPTER_STYLE.get() == ChapterStyle.COLOR) {
            List<Integer> colors = ClientSettings.CHAPTER_COLORS.get();
            graphics.fill(x, y, x + width, y + height, 0xFF000000 | colors.get(index % colors.size()));
            return;
        }
        List<ResourceLocation> hatches = hatches(chapter, dimension);
        if (hatches.isEmpty()) return;
        ResourceLocation hatch = hatches.get(index % hatches.size());
        boolean vivid = ClientSettings.CHAPTER_STYLE.get() == ChapterStyle.VIVID_HATCH;
        int wash = vivid ? PixelArt.brightened(ChapterHatches.wash(hatch)) : PixelArt.inkedColor(ChapterHatches.wash(hatch));
        graphics.fill(x, y, x + width, y + height, wash);
        float tileWidth = (float) ChapterHatches.TILE_WIDTH / JournalSprites.ART_SCALE;
        float tileHeight = (float) ChapterHatches.TILE_HEIGHT / JournalSprites.ART_SCALE;
        PixelArt art = PixelArt.begin(graphics, hatch, ChapterHatches.TILE_WIDTH, ChapterHatches.TILE_HEIGHT);
        PixelArt.vivid(vivid);
        PixelArt.inked(!vivid);
        for (float top = 0; top < height; top += tileHeight) {
            float rows = Math.min(tileHeight, height - top);
            for (float left = 0; left < width; left += tileWidth) {
                float columns = Math.min(tileWidth, width - left);
                art.quad(x + left, y + top, columns, rows, 0, 0, columns * JournalSprites.ART_SCALE, rows * JournalSprites.ART_SCALE);
            }
        }
        art.end();
        PixelArt.vivid(false);
        PixelArt.inked(false);
        if (width < inner) graphics.fill(x + width - 1, y, x + width, y + height, edge(wash));
    }

    private static int edge(int wash) {
        return Math.min(0xFF, (wash >>> 24) * EDGE_OPACITY) << 24 | wash & 0xFFFFFF;
    }

    private static List<ResourceLocation> hatches(ResourceLocation chapter, @Nullable ResourceLocation dimension) {
        Set<ResourceLocation> source = ClientSettings.CHAPTER_HATCHES.get();
        if (source != customSource) {
            customSource = source;
            custom = List.copyOf(source);
        }
        if (!custom.isEmpty()) return custom;
        List<ResourceLocation> listed = ChapterHatches.forChapter(chapter);
        if (!listed.isEmpty()) return listed;
        return dimension == null ? ChapterHatches.samples() : ChapterHatches.forDimension(dimension);
    }
}
