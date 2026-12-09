package dev.elifian.journal.common.map;

final class TileRegion {

    final short[] tiles = new short[RegionPos.CHUNKS];
    final int[] scanned = new int[RegionPos.CHUNKS];
    boolean dirty;
    long usedAt;
}
