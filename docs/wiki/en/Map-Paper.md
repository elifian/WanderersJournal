# Map Paper

The unexplored paper of the map and the minimap is client art a resource pack changes: motifs, handwritten notes, ink bleed, wear and creases. Every decoration is picked by a hash of the dimension and the position and says nothing about the world.

## Motifs

Sets in `assets/<ns>/wanderers_journal/backdrops/<name>.json`:

```json
{
  "dimensions": ["minecraft:the_nether"],
  "textures": ["wanderers_journal:textures/gui/journal/backdrop/nether/clouds_1.png"]
}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `dimensions` | list of ids | `[]` | Dimensions the textures are added to |
| `textures` | list of textures | required, non-empty | Motif PNGs |

- Every set listing a dimension adds its textures to it; the set `wanderers_journal:default` serves dimensions no set lists. A file at the same path in a higher pack replaces the shipped one, such as `assets/wanderers_journal/wanderers_journal/backdrops/nether.json`.
- Shipped sets: Overworld (waves, haze), Nether (smouldering clouds, embers), End (stars, void), Astral and Setback (constellations), the Abyss (bubbles), default (specks, haze).
- A motif's painted part is at most 32x32 pixels; transparent margins are cut off. One texture pixel is one map texel, 16 to a cell. Motifs are painted in ink at partial opacity: the alpha is the strength on the paper.
- The paper is split into slots of 48x48 blocks. A slot gets a motif at a spot picked inside it, with a chance of up to 50% scaled by client `parchment.backdropDensity`. Where two motifs would come closer than 4 blocks, only the one ranked higher by a position hash stays; a motif that would touch an explored cell or a note is left out.

## Notes

Lists in `assets/<ns>/wanderers_journal/notes/<language>.json`, such as `en_us.json`:

```json
{
  "notes": ["not been here", "water?"],
  "dimensions": {
    "minecraft:the_nether": ["too hot", "ash"]
  },
  "biomes": [
    {"match": ["minecraft:swamp", "minecraft:mangrove_swamp"], "notes": ["mud to the knee", "frogs"]},
    {"match": ["#minecraft:is_ocean"], "notes": ["open water", "need a boat"]}
  ],
  "near": {
    "death": ["died near here"],
    "rumor": ["they say gold"],
    "structure": ["walls ahead"]
  }
}
```

- Files of one language from every pack and namespace add up; a pack adds notes and never removes shipped ones. The game language picks the file; without one `en_us` is used.
- A dimension listed under `dimensions` uses only its own notes.
- A note takes its list from what lies around it, the first that fits: the `near` lists in context order; then, for the share `parchment.notesBiomeChance` (0.25) of notes, the `biomes` entry of the nearest explored chunk within 6 chunks; then the dimension list; then `notes`. `parchment.notesEvents` off skips the `near` step.
- `biomes` is ordered: the first entry whose `match` (ids or `#tags`) fits wins. Entries from higher packs come first, so a pack can take a biome over.
- Notes at most 4 slots apart never show the same text. The choice depends only on the world position, never on zoom.
- A note keeps inside a block of 8x8 cells and is left out where it would touch an explored cell, so notes should be short.
- Shipped languages: en_us, ru_ru, de_de, fr_fr, es_es, it_it, pt_br, pl_pl, uk_ua, tr_tr, cs_cz, nl_nl.

## Note contexts

A `near` key names a context file, `assets/<ns>/wanderers_journal/note_contexts/<path>.json`. A bare key such as `death` means `wanderers_journal:death`; a file with a shipped id replaces it.

```json
{"near": {"type": "marker", "marker_type": "wanderers_journal:house"}, "radius": 96, "order": 5}
```

| `near.type` | Extra fields | Matches |
| --- | --- | --- |
| `marker` | `tag`, `marker_type` (either or both) | Markers with that full tag (the death marker's is `wanderers_journal:death`) or type |
| `rumor` | | Any rumour circle, measured to its edge |
| `structure` | `tiles` (optional) | A structure tile, optionally only these tile ids |

`radius` is in blocks; a lower `order` is checked first. The shipped `death`, `rumor` and `structure` contexts take 160 blocks and orders 0 to 2. A structure tile is one whose texture lies in a `structures/` folder.

## The quill font

Notes are written in `wanderers_journal:quill`: one bitmap provider per script in `assets/wanderers_journal/font/quill.json` (`quill_latin.png`, `quill_cyrillic.png`, `quill_latin_ext.png`), then a reference to `minecraft:default` for missing characters. A resource pack adds a script by overriding `font/quill.json` with one more bitmap provider before the reference.

## Bleed, wear and creases

Plain textures in `assets/wanderers_journal/textures/gui/journal/parchment/`:

| File | Layout |
| --- | --- |
| `bleed.png` | 16 px tiles; columns are variants, rows are north, east, south, west, then north-east, south-east, south-west, north-west corners |
| `wear.png` | 32 px stains on top, scuffs below |
| `crease.png` | two vertical, then two horizontal 16 px strips, drawn every 64 chunks |

![wear.png and crease.png with their parts numbered](../images/tiles/paper_sheets.png)

1. Stains, the top row of `wear.png`.
2. Scuffs, the bottom row. All 8 pieces are variants; a blank 2x2 block of cells gets one with a 6% chance.
3. Vertical crease strips, drawn on unexplored cells of every 64th chunk column.
4. Horizontal crease strips, drawn along every 64th chunk row.

![bleed.png and where each of its rows is drawn](../images/tiles/paper_bleed.png)

1. North: drawn in an unexplored cell whose north neighbour is explored.
2. East: the east neighbour is explored.
3. South.
4. West.
5. North-east corner: the north-east neighbour is explored, the north and east ones are not.
6. South-east corner, likewise.
7. South-west corner.
8. North-west corner.

Client settings in the `parchment` group switch each layer, see [Configuration](Configuration.md#parchment).

![Unexplored paper around a few explored chunks](../images/tiles/paper_layers.png)

1. A motif, one texture pixel per map texel.
2. A wear stain on a blank 2x2 block of cells.
3. Creases, broken where they cross explored cells.
4. Bleed along the explored edge, drawn after wear, creases and motifs.

See also: [Journal Look](Journal-Look.md), [Tile Textures](Tile-Textures.md)
