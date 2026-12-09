package dev.elifian.journal.common.api;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/**
 * How a map tile is drawn, the code form of a {@code assets/<namespace>/wanderers_journal/tiles/<tile>.json} file.
 * Every tile reference may name a group ({@code #mymod:volcanic}), which stands for all tiles listing that group except this one.
 *
 * @param textures tile sheets with their weights; one is rolled per resource reload unless a sheet sits under {@code /structures/}, then each chunk picks one
 * @param groups groups this tile belongs to, so other tiles can join or flow into all of them with one reference
 * @param stitch tiles this one joins without an edge, and on which axes; joining is one-sided, the other tile still draws its edge unless it joins back
 * @param shoreWater the water this tile is a shore of: it joins every tile that no tile of the water joins
 * @param flowsInto tiles this one draws its edges over instead of paper; toward one it also stitches, its fill dithers into that tile's fill near the seam
 */
public record TileTextureSpec(List<Texture> textures, List<ResourceLocation> groups, Map<TileRef, Stitch> stitch, Optional<TileRef> shoreWater, List<TileRef> flowsInto) {

    /** Copies the collections; throws {@link IllegalArgumentException} without textures. */
    public TileTextureSpec {
        if (textures.isEmpty()) throw new IllegalArgumentException("A tile needs at least one texture");
        textures = List.copyOf(textures);
        groups = List.copyOf(groups);
        stitch = Map.copyOf(stitch);
        flowsInto = List.copyOf(flowsInto);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** One tile sheet, a PNG path such as {@code mymod:textures/tiles/ash.png}; {@code weight} is how many draws of the roll it gets. */
    public record Texture(ResourceLocation texture, int weight) {

        /** Throws {@link IllegalArgumentException} for a weight below 1. */
        public Texture {
            if (weight < 1) throw new IllegalArgumentException("Texture weight must be positive: " + weight);
        }
    }

    /** The axes along which two tiles join without an edge. */
    public enum Stitch implements StringRepresentable {
        BOTH("both"),
        HORIZONTAL("horizontal"),
        VERTICAL("vertical");

        private final String name;

        Stitch(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /**
     * Collects a definition step by step. A water tile, for example: {@code builder().texture(lava, 1).group(MOLTEN).stitch(Stitch.BOTH, TileRef.group(MOLTEN)).flowInto(TileRef.group(MOLTEN)).build()},
     * and its shore: {@code builder().texture(crust, 1).shore(TileRef.group(MOLTEN)).stitch(Stitch.BOTH, TileRef.group(MOLTEN)).build()}.
     * A sparser biome mixes in plain ground sheets by weight; they mix only when their seam pixels match the object sheets.
     */
    public static final class Builder {

        private final List<Texture> textures = new ArrayList<>();
        private final List<ResourceLocation> groups = new ArrayList<>();
        private final Map<TileRef, Stitch> stitch = new LinkedHashMap<>();
        private Optional<TileRef> shoreWater = Optional.empty();
        private final List<TileRef> flowsInto = new ArrayList<>();

        private Builder() {
        }

        public Builder texture(ResourceLocation texture, int weight) {
            textures.add(new Texture(texture, weight));
            return this;
        }

        public Builder group(ResourceLocation... groups) {
            this.groups.addAll(List.of(groups));
            return this;
        }

        /** A later stitch for the same reference replaces the earlier one. */
        public Builder stitch(Stitch stitching, TileRef... tiles) {
            for (TileRef tile : tiles) stitch.put(tile, stitching);
            return this;
        }

        public Builder shore(TileRef water) {
            shoreWater = Optional.of(water);
            return this;
        }

        public Builder flowInto(TileRef... tiles) {
            flowsInto.addAll(List.of(tiles));
            return this;
        }

        /** Throws {@link IllegalArgumentException} without textures. */
        public TileTextureSpec build() {
            return new TileTextureSpec(textures, groups, stitch, shoreWater, flowsInto);
        }
    }
}
