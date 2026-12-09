package dev.elifian.journal.common.client.map;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class TextureSet {

    static final TextureSet NONE = new TextureSet(new TextureBatch[0], new TextureBatch[0], false);

    private final TextureBatch[] variants;
    private final TextureBatch[] edgeVariants;
    private final boolean structure;
    private final Set<TextureSet> stitchBoth = new HashSet<>();
    private final Set<TextureSet> stitchHorizontal = new HashSet<>();
    private final Set<TextureSet> stitchVertical = new HashSet<>();
    private final Set<TextureSet> flowsInto = new HashSet<>();
    private List<TextureSet> waters = List.of();

    TextureSet(TextureBatch[] variants, TextureBatch[] edgeVariants, boolean structure) {
        this.variants = variants;
        this.edgeVariants = edgeVariants;
        this.structure = structure;
    }

    boolean structure() {
        return structure;
    }

    TextureBatch variant(int variation) {
        return variants[variation % variants.length];
    }

    TextureBatch edgeVariant(int variation) {
        return edgeVariants[variation % edgeVariants.length];
    }

    TextureBatch[] variants() {
        return variants;
    }

    boolean drawable() {
        return variants.length > 0;
    }

    void stitchBoth(TextureSet other) {
        stitchBoth.add(other);
        stitchHorizontal.add(other);
        stitchVertical.add(other);
    }

    void stitchHorizontal(TextureSet other) {
        stitchHorizontal.add(other);
    }

    void stitchVertical(TextureSet other) {
        stitchVertical.add(other);
    }

    void shoreOf(List<TextureSet> waters) {
        this.waters = waters;
    }

    void flowInto(TextureSet other) {
        flowsInto.add(other);
    }

    boolean drawsOver(TextureSet other) {
        return flowsInto.contains(other);
    }

    boolean stitchesTo(TextureSet other) {
        if (other == this || stitchBoth.contains(other)) return true;
        if (!shoresOnto(other)) return false;
        for (TextureSet water : waters) {
            if (water.stitchesTo(other)) return false;
        }
        return true;
    }

    boolean stitchesHorizontally(TextureSet other) {
        if (other == this || stitchHorizontal.contains(other)) return true;
        if (!shoresOnto(other)) return false;
        for (TextureSet water : waters) {
            if (water.stitchesHorizontally(other)) return false;
        }
        return true;
    }

    boolean stitchesVertically(TextureSet other) {
        if (other == this || stitchVertical.contains(other)) return true;
        if (!shoresOnto(other)) return false;
        for (TextureSet water : waters) {
            if (water.stitchesVertically(other)) return false;
        }
        return true;
    }

    private boolean shoresOnto(TextureSet other) {
        return !waters.isEmpty() && !flowsInto.contains(other);
    }
}
