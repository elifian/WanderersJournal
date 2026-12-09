package dev.elifian.journal.common.map;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

final class RevealJob {

    final ServerLevel level;
    final LongArrayList loading = new LongArrayList();
    private final long[] chunks;
    private int next;
    int revealed;

    RevealJob(ServerLevel level, ChunkPos center, int radius) {
        this.level = level;
        int side = 2 * radius + 1;
        chunks = new long[side * side];
        int count = 0;
        chunks[count++] = center.toLong();
        for (int ring = 1; ring <= radius; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                chunks[count++] = ChunkPos.asLong(center.x + dx, center.z - ring);
                chunks[count++] = ChunkPos.asLong(center.x + dx, center.z + ring);
            }
            for (int dz = 1 - ring; dz < ring; dz++) {
                chunks[count++] = ChunkPos.asLong(center.x - ring, center.z + dz);
                chunks[count++] = ChunkPos.asLong(center.x + ring, center.z + dz);
            }
        }
    }

    int size() {
        return chunks.length;
    }

    boolean hasNext() {
        return next < chunks.length;
    }

    long next() {
        return chunks[next++];
    }

    boolean done() {
        return !hasNext() && loading.isEmpty();
    }
}
