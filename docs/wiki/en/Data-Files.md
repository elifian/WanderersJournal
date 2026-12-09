# Data Files

Every folder Wanderer's Journal reads from datapacks and resource packs, with the page that covers each format. `<ns>` is the pack's namespace.

```mermaid
flowchart LR
    D["Datapack files"] -->|"server start, /reload"| S["Server: tiles, bestiary, finds, rumours, block markers, line styles"]
    R["Resource pack files"] -->|"resource reload"| C["Client: tile textures, marker types, hatches, tabs, typefaces, paper"]
    S -->|"sent to players"| J["What the player sees in the journal"]
    C --> J
```

## Datapack (`data/<ns>/wanderers_journal/`)

`/reload` swaps these at once. A broken file is skipped with a warning in the log.

| Folder | Contents | Page |
| --- | --- | --- |
| `biome_tiles/` | Which tile a biome draws as, with hills and peaks | [Biome Tiles](Biome-Tiles.md) |
| `tile_triggers/` | Tiles chosen by the blocks on a chunk's surface | [Biome Tiles](Biome-Tiles.md#tile-triggers) |
| `structure_tiles/` | Tiles for structure pieces | [Biome Tiles](Biome-Tiles.md#structure-tiles) |
| `bestiary/` | Hiding creatures, changing habitat, drops, danger | [Bestiary Data](Bestiary-Data.md) |
| `finds/` | Find entries | [Finds Data](Finds-Data.md) |
| `rumors/` | Rumours and their triggers | [Rumours Data](Rumours-Data.md) |
| `block_markers/` | Rules that give blocks a marker | [Block Markers](Block-Markers.md) |
| `stroke_styles/` | Line styles of the pen | [Journal Look](Journal-Look.md#line-styles) |

Tags read by the mod:

| Tag | Shipped values | Use |
| --- | --- | --- |
| `#wanderers_journal:water` (biome) | `#c:is_ocean`, `#c:is_river`, Hybrid Aquatic trenches | Counts as water in the surface scan |
| `#wanderers_journal:shore` (biome) | `#c:is_beach`, `#c:is_stony_shores`, `hybrid_aquatic:tide_pools` | Counts as shore in the surface scan |
| `#wanderers_journal:ink/<colour>` (item) | `#c:dyes/<colour>` | Loads ink of that colour |
| `#wanderers_journal:ink/prismatic` (item) | `wanderers_journal:multi_dye` | Loads prismatic ink |
| `#wanderers_journal:journal_compasses` (item) | `minecraft:compass` | Attaches to the journal |

## Resource pack (`assets/<ns>/wanderers_journal/`)

| Folder or file | Contents | Page |
| --- | --- | --- |
| `tiles/<tile>.json` | Textures, stitching, shores, groups of a tile | [Tile Textures](Tile-Textures.md) |
| `markers/` | Marker types | [Journal Look](Journal-Look.md#marker-types) |
| `hatches/` | Chapter hatches of the bestiary and finds | [Journal Look](Journal-Look.md#chapter-hatches) |
| `tab_shapes/` | Tab outlines | [Journal Look](Journal-Look.md#tab-shapes) |
| `typefaces/` | Lettering choices | [Journal Look](Journal-Look.md#typefaces) |
| `notice_icons/<slot>.json` (namespace `wanderers_journal` only) | Toast icons | [Journal Look](Journal-Look.md#toast-icons) |
| `pen_palette.json` (namespace `wanderers_journal` only) | Pen colours | [Journal Look](Journal-Look.md#pen-palette) |
| `backdrops/` | Paper motifs per dimension | [Map Paper](Map-Paper.md#motifs) |
| `notes/<language>.json` | Handwritten notes | [Map Paper](Map-Paper.md#notes) |
| `note_contexts/` | Where `near` notes apply | [Map Paper](Map-Paper.md#note-contexts) |

Plain textures: tile sheets usually under `textures/tiles/`, paper under `textures/gui/journal/parchment/`, scraps under `textures/gui/journal/scrap/`, the quill font in `assets/wanderers_journal/font/quill.json`.

The Antique Atlas tile table (`migration/aa_tiles.json`) is read from the mod jar and cannot be changed by a datapack.

See also: [Biome Tiles](Biome-Tiles.md), [Tile Textures](Tile-Textures.md)
