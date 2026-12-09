package dev.elifian.journal.common.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.resources.ResourceLocation;

/**
 * One tile, or every tile of a group, as named in a tile definition; written {@code mymod:ash} or {@code #mymod:volcanic}.
 * A tile joins a group by listing it in {@link TileTextureSpec#groups}; a group reference never includes the tile that makes it.
 */
public record TileRef(ResourceLocation id, boolean group) {

    public static final Codec<TileRef> CODEC = Codec.STRING.comapFlatMap(TileRef::parse, TileRef::toString);

    public static TileRef tile(ResourceLocation id) {
        return new TileRef(id, false);
    }

    public static TileRef group(ResourceLocation id) {
        return new TileRef(id, true);
    }

    private static DataResult<TileRef> parse(String text) {
        boolean group = text.startsWith("#");
        return ResourceLocation.read(group ? text.substring(1) : text).map(id -> new TileRef(id, group));
    }

    @Override
    public String toString() {
        return group ? "#" + id : id.toString();
    }
}
