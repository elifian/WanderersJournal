package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.TileTint;
import dev.elifian.journal.common.api.WorldWrap.Period;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.util.ARGB;
//#else
import net.minecraft.util.FastColor;
//#endif

final class TileTints {

    static final int NONE = 0xFFFFFFFF;

    private TileTints() {
    }

    static int tint(ResourceKey<Level> dimension, @Nullable Period period, List<ResourceLocation> tiles, short index, int chunkX, int chunkZ) {
        List<TileTint> tints = JournalApi.tileTints();
        if (tints.isEmpty()) return NONE;
        ResourceLocation tile = index < tiles.size() ? tiles.get(index) : TileTextures.UNKNOWN;
        int wrappedX = ClientMapCache.wrapChunkX(period, chunkX);
        int wrappedZ = ClientMapCache.wrapChunkZ(period, chunkZ);
        int color = NONE;
        for (TileTint tint : tints) {
//#if MC >= 26.1
            //$$ color = ARGB.multiply(color, tint.tint(dimension, wrappedX, wrappedZ, tile));
//#else
            color = FastColor.ARGB32.multiply(color, tint.tint(dimension, wrappedX, wrappedZ, tile));
//#endif
        }
        return color;
    }

    static long[] stamps() {
        List<TileTint> tints = JournalApi.tileTints();
        long[] stamps = new long[tints.size()];
        for (int i = 0; i < stamps.length; i++) stamps[i] = tints.get(i).stamp();
        return stamps;
    }

    static boolean same(long[] stamps) {
        List<TileTint> tints = JournalApi.tileTints();
        if (tints.size() != stamps.length) return false;
        for (int i = 0; i < stamps.length; i++) {
            if (tints.get(i).stamp() != stamps[i]) return false;
        }
        return true;
    }
}
