package dev.elifian.journal.common.map;

final class KnowledgeRegion {

    final long[] bits = new long[RegionPos.WORDS];
    boolean dirty;
    long usedAt;

    boolean has(int index) {
        return RegionPos.has(bits, index);
    }

    boolean add(int index) {
        if (RegionPos.has(bits, index)) return false;
        RegionPos.set(bits, index);
        dirty = true;
        return true;
    }

    void remove(int index) {
        if (!RegionPos.has(bits, index)) return;
        RegionPos.clear(bits, index);
        dirty = true;
    }
}
