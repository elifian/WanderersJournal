//#file-if MC < 26.1
package dev.elifian.journal.common.compat.sable;

import dev.elifian.journal.common.map.SubLevelPlots;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import net.minecraft.world.level.Level;

public final class SableCompat {

    private SableCompat() {
    }

    public static void install() {
        SubLevelPlots.install(SableCompat::inPlot);
    }

    private static boolean inPlot(Level level, int chunkX, int chunkZ) {
        SubLevelContainer container = SubLevelContainer.getContainer(level);
        return container != null && container.inBounds(chunkX, chunkZ);
    }
}
