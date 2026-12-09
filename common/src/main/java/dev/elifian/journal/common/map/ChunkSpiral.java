package dev.elifian.journal.common.map;

import java.util.Arrays;
import java.util.Comparator;

public final class ChunkSpiral {

    private static final int MAX_RADIUS = 32;
    private static final int[][] CACHE = new int[MAX_RADIUS + 1][];

    private ChunkSpiral() {
    }

    public static int[] offsets(int radius) {
        int clamped = Math.clamp(radius, 1, MAX_RADIUS);
        int[] offsets = CACHE[clamped];
        if (offsets == null) {
            offsets = build(clamped);
            CACHE[clamped] = offsets;
        }
        return offsets;
    }

    public static int dx(int packed) {
        return (short) packed;
    }

    public static int dz(int packed) {
        return packed >> 16;
    }

    private static int[] build(int radius) {
        int limit = radius * radius + radius;
        int[] packed = new int[(2 * radius + 1) * (2 * radius + 1)];
        int count = 0;
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                if (dx * dx + dz * dz <= limit) packed[count++] = dz << 16 | (dx & 0xFFFF);
            }
        }
        return Arrays.stream(packed, 0, count).boxed().sorted(Comparator.comparingInt(ChunkSpiral::distance)).mapToInt(Integer::intValue).toArray();
    }

    private static int distance(int packed) {
        return dx(packed) * dx(packed) + dz(packed) * dz(packed);
    }
}
