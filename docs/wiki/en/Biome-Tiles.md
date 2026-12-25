# Biome Tiles

How the server picks a tile for a chunk: biome rules with hills and peaks, block triggers, and structure pieces. The tile's look is a resource pack matter, see [Tile Textures](Tile-Textures.md); the [Aseprite Extension](Aseprite-Extension.md) previews a sheet while it is drawn.

## Order of decision

1. A tile pinned by a mod (`JournalApi.overrideTile`) wins.
2. Otherwise the terrain tile: a tile trigger if one fires, else the surface scan with biome rules.
3. A matching structure tile rule replaces the terrain tile.
4. Tile providers from mods are asked, highest priority first; the first that returns a tile wins. When nothing matched so far, they are handed `wanderers_journal:unknown` as the current tile.

## Biome rules

Files in `data/<ns>/wanderers_journal/biome_tiles/*.json`, each one rule or a list of rules. From the shipped `minecraft.json`:

```json
[
  {"biomes": ["minecraft:forest"], "tile": "wanderers_journal:forest", "hills": "wanderers_journal:forest_hills", "peaks": "wanderers_journal:mountains"},
  {"biomes": ["minecraft:windswept_hills"], "tile": "wanderers_journal:hills"}
]
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `biomes` | id or `#tag`, string or list | required | Biomes the rule matches |
| `tile` | tile id | required | Tile of the biome |
| `hills` | tile id | `tile` | Tile of hilly chunks |
| `peaks` | tile id | `hills`, else `tile` | Tile of peak chunks |
| `priority` | integer | 0 | Weight against other matching rules |

When several rules match a biome, the score `priority × 2`, plus 1 for an exact id (0 for a tag), decides; on a tie the rule loaded later wins. The shipped `fallback.json` catches modded biomes by common tags with negative priorities, so any exact rule beats it:

```json
{"biomes": ["#c:is_birch_forest"], "tile": "wanderers_journal:birch", "hills": "wanderers_journal:birch_hills", "peaks": "wanderers_journal:mountains", "priority": -36}
```

Shipped rule files besides `minecraft.json` and `fallback.json` cover Astral Dimension, Create: Abyss, Fights & Frights, Hybrid Aquatic, Nether Experience, Thaumaturge, The Beyond and The Sift.

## The surface scan

In the Overworld each of the chunk's 256 columns votes for the tile of its biome:

- biomes in `#minecraft:is_ocean`, `#minecraft:is_river` or `#wanderers_journal:water` vote with weight 4, `#minecraft:is_beach` and `#wanderers_journal:shore` with 3, land with 1;
- a column more than 7 blocks below sea level votes `wanderers_journal:ravine` with weight 12, lava votes `wanderers_journal:lava` with weight 6;
- surface water in a shore biome votes `wanderers_journal:water`, in a land biome `wanderers_journal:ow_river` or, in swamp biomes (`#minecraft:has_structure/ruined_portal_swamp`), `wanderers_journal:swamp_water`.

The tile with most votes wins. With at least 64 land columns, an average surface 55 blocks above sea level or relief of `map.peakRelief` (32) gives the rule's `peaks` tile; 30 blocks or `map.hillRelief` (10) give `hills`.

![Columns of one coastal chunk voting, and the tile the chunk gets](../images/tiles/biome_votes.png)

1. 60 ocean columns vote `water` with weight 4: 240.
2. 46 beach columns vote `shore` with weight 3: 138.
3. 150 plains columns vote `plains` with weight 1: 150.
4. `water` has the most votes, so the chunk is drawn as water.

![Plains turning into hills and peaks](../images/tiles/biome_hills.png)

1. The shipped `minecraft:plains` rule draws flat chunks with its `tile`, `plains`.
2. Hilly chunks take its `hills`, `hills`.
3. Peak chunks take its `peaks`, `mountains_naked`.

The Nether and the End have their own scans: lava and lava shores in the Nether, void and end stone in the End.

## Tile triggers

Files in `data/<ns>/wanderers_journal/tile_triggers/*.json` draw a tile when enough surface blocks match, replacing the surface scan. Shipped:

```json
{"blocks": ["#consort:atlas_taint"], "except_biome_namespaces": ["thaumaturge"], "min": 8, "priority": 100, "tile": "wanderers_journal:thaumaturge_taint"}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `blocks` | id or `#tag`, string or list | required | Blocks that count |
| `min` | integer 1-256 | 16 | Columns whose top block (leaves ignored) must match |
| `tile` | tile id | required | Tile drawn when the trigger fires |
| `priority` | integer | 0 | Higher is checked first; the first that passes wins |
| `except_biome_namespaces` | list of strings | `[]` | Columns in biomes of these namespaces do not count |

## Structure tiles

Files in `data/<ns>/wanderers_journal/structure_tiles/*.json` draw structure pieces. From the shipped `nether_fortress.json`:

```json
[
  {"pieces": ["minecraft:nemt"], "tile": "wanderers_journal:nether_throne", "priority": 160},
  {"pieces": ["minecraft:nebs"], "tile_x": "wanderers_journal:nether_bridge_x", "tile_z": "wanderers_journal:nether_bridge_z", "span": true, "priority": 100}
]
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `pieces` | list of ids | `[]` | Structure piece types, or jigsaw template ids such as `minecraft:village/plains/streets/corner_01` |
| `piece_words` | list of strings | `[]` | Words of a jigsaw template's file name and its folder, split at `/`, `_` and `-`: `["church", "temple"]` matches `mymod:village/houses/old_temple_2` |
| `structures` | list of ids or `#tags` | `[]` (any) | Structures the piece must belong to |
| `tile` | tile id | | Tile of the piece |
| `tile_x`, `tile_z` | tile ids | | Tiles for pieces running along X or Z; both or neither |
| `span` | boolean | `false` | A piece longer than 16 blocks covers every chunk along its centre line; otherwise only the chunk at its centre |
| `priority` | integer | 0 | The highest matching rule wins |

A rule needs `pieces`, `piece_words` or `structures`, and `tile` or both `tile_x` and `tile_z`. The shipped village and fortress rules use priorities 80 to 160. Villages of other mods that add their structures to `#minecraft:village` (Luki's Grand Capitals, ChoiceTheorem's Overhauled Village, Towns and Towers) get tiles from shipped `piece_words` rules with priorities 20 to 60, so an exact `pieces` rule above 60 overrides them.

![A Nether fortress bridge crossing over lava](../images/tiles/biome_structures.png)

1. A straight bridge piece (`minecraft:nebs`) running along X: `span` puts `nether_bridge_x` on every chunk along its centre line.
2. The same piece running along Z takes `nether_bridge_z`.
3. The crossing (`minecraft:nebcr`, priority 120) beats the spans and draws `nether_bridge`. Lava stitches every bridge tile, so it stays whole and the bridges draw their edges toward it.

See also: [Tile Textures](Tile-Textures.md), [API: Map Tiles](API-Map-Tiles.md), [Data Files](Data-Files.md), [Aseprite Extension](Aseprite-Extension.md)
