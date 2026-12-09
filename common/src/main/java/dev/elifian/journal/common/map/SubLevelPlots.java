package dev.elifian.journal.common.map;

import net.minecraft.world.level.Level;

public final class SubLevelPlots {
    private static Plots plots = (level, chunkX, chunkZ) -> false;

    private SubLevelPlots() {
    }

    public static void install(Plots installed) {
        plots = installed;
    }

    static boolean contains(Level level, int chunkX, int chunkZ) {
        return plots.contains(level, chunkX, chunkZ);
    }

    @FunctionalInterface
    public interface Plots {
        boolean contains(Level level, int chunkX, int chunkZ);
    }
}
