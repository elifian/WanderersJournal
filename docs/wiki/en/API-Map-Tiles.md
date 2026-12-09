# API: Map Tiles

Reading and changing map tiles from code: tile providers, overrides, explored chunks, tints, overlays, tile textures, the client map and world wrap.

Examples use Minecraft 1.21.1 names. On 26.x, `ResourceLocation` is `Identifier` and `GuiGraphics` is `GuiGraphicsExtractor`; the API is otherwise the same.

## Server side

All of these run on the server thread.

| Method | Effect |
| --- | --- |
| `tile(level, chunk)` | Stored tile of a chunk, or `null` |
| `rescan(level, chunk)` | Scan the chunk again |
| `explored(player, dimension, chunk)` | Whether the player's map knows the chunk |
| `explore(player, level, chunk)` | Add one chunk to the player's map |
| `reveal(player, radius, finished)` | Add every chunk within `radius`; a new reveal cancels the running one; `false` when the player has no map |
| `registerTileListener(listener)` | Hear every change of a stored tile with the old and new id |
| `overrideTile(level, chunk, tile)` | Pin a tile; `null` removes the pin and rescans |
| `tileOverride(level, chunk)` | The pinned tile, or `null` |

An override is saved with the world, wins over data rules and tile providers, and shows at once. A tile provider suits tiles that follow world state; an override suits hand-placed ones.

## Tile providers

A `TileProvider` sees the chunk and the tile chosen so far (`wanderers_journal:unknown` when nothing matched) and returns a replacement or `null`. Higher priority runs first, the first non-null answer wins, and the same id replaces an earlier registration.

```java
JournalApi.registerTileProvider(ResourceLocation.fromNamespaceAndPath("mymod", "corruption"), 100, (level, chunk, current) -> Corruption.isCorrupted(level, chunk.getPos()) ? ResourceLocation.fromNamespaceAndPath("mymod", "corrupted") : null);
```

The tile needs textures, from a pack file or `registerTileTextures`.

## Tile textures from code

`registerTileTextures(tile, spec)` declares a tile set with the fields of the JSON file ([Tile Textures](Tile-Textures.md)). It is called during client setup; the spec is applied on every resource reload, and a pack file for the same tile replaces it.

```java
JournalApi.registerTileTextures(ResourceLocation.fromNamespaceAndPath("mymod", "corrupted"), new TileTextureSpec(
        List.of(new TileTextureSpec.Texture(ResourceLocation.fromNamespaceAndPath("mymod", "textures/tiles/corrupted.png"), 1)),
        List.of(), Map.of(), Optional.empty(), List.of()));
```

`TileTextureSpec(textures, groups, stitch, shoreWater, flowsInto)` throws when `textures` is empty or a weight is not positive. `TileRef` is a tile id or a `#group`.

## Tints

A `TileTint` returns an ARGB multiplier per chunk, applied on the map, the minimap, scraps and exports; several tints multiply. The drawn picture is cached, so `stamp()` must return a new value whenever the answers would change.

```java
JournalApi.registerTileTint(new TileTint() {
    @Override
    public int tint(ResourceKey<Level> dimension, int chunkX, int chunkZ, ResourceLocation tile) {
        return Seasons.isWinter() ? 0xFFD8E4FF : 0xFFFFFFFF;
    }

    @Override
    public long stamp() {
        return Seasons.revision();
    }
});
```

## Overlays

A `MapOverlay` draws on the map. `render` draws on top; `renderGround` draws right over the tiles, under paper wear, notes, highlights and markers, for territory fills or grids. `tooltip` and `mouseClicked` work on the journal map only. `clearings` keeps paper decorations off the overlay's drawing: `around` clears drawn objects in a circle, `rect` a rectangle turned by degrees, `cutout` an icon silhouette.

`MapProjection` converts between world and screen (`screenX`, `screenY`, `worldX`, `worldZ`), gives the area and `scale()`, and `kind()` tells where it draws:

| `MapKind` | Where |
| --- | --- |
| `JOURNAL` | The journal map, the only kind with a pointer and clicks |
| `MINIMAP` | The minimap |
| `SCRAP` | A scrap picture, cached |
| `EXPORT` | A saved PNG |

`compact()` is true for the minimap and scraps. Registered overlays also draw on scraps and exports.

## The client map

`JournalApi.clientMap()` reads what the player's journal shows, for minimaps and web maps of other mods:

| Method | Returns |
| --- | --- |
| `tile(dimension, chunkX, chunkZ)` | The chunk's tile, or `null` |
| `known(dimension, chunkX, chunkZ)` | Whether the player's map knows it |
| `heard(dimension, chunkX, chunkZ)` | Whether it is known by hearsay only |
| `revision()` | A counter that grows on every change |

## World wrap

A mod whose dimensions repeat registers a `WorldWrap`; `period(dimension)` returns `WorldWrap.Period(minX, minZ, size)` or `null`. Sizes are multiples of 16. The last registration wins.

See also: [Biome Tiles](Biome-Tiles.md), [Tile Textures](Tile-Textures.md), [API](API.md)
