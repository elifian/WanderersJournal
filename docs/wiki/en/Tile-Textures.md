# Tile Textures

How a tile is drawn: the tile file, the 32x48 sheet layout, variants and fills, and how neighbouring tiles meet (stitching, `flows_into`, shores, groups).

## The tile file

`assets/<ns>/wanderers_journal/tiles/<tile>.json` describes tile `<ns>:<tile>`. The shipped `water.json`:

```json
{
  "groups": ["wanderers_journal:water"],
  "stitch": {"#wanderers_journal:water": "both"},
  "flows_into": ["#wanderers_journal:water"],
  "textures": [
    {"texture": "wanderers_journal:textures/tiles/overworld/water/water.png"},
    {"texture": "wanderers_journal:textures/tiles/overworld/water/water2.png"}
  ]
}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `textures` | list of `{"texture": id, "weight": int}` | required, non-empty | Sheet variants; `weight` defaults to 1 |
| `groups` | list of ids | `[]` | Groups the tile joins |
| `stitch` | map of tile ref to `both`, `horizontal`, `vertical` | `{}` | Neighbours this tile stays whole toward |
| `flows_into` | list of tile refs | `[]` | Neighbours whose texture shows past this tile's outline |
| `shore` | `{"water": tile ref}` | none | Makes the tile a shore of that water |

A tile ref is a tile id or `#group`. A tile without a file and without a registration from code draws as paper.

## Sheet layout

A sheet is 32x48 pixels: 4 columns by 6 rows of 8x8 quarters, in the RPG Maker A2 autotile layout. A chunk on the map is drawn from 2x2 quarters, and each quarter picks its piece from its two side neighbours and the diagonal one.

```
          x 0-7      x 8-15     x 16-23    x 24-31
y  0-7    single     single     inner      inner
y  8-15   single     single     inner      inner
y 16-23   NW corner  N edge     N edge     NE corner
y 24-31   W edge     fill       fill       E edge
y 32-39   W edge     fill       fill       E edge
y 40-47   SW corner  S edge     S edge     SE corner
```

- **Single** (top left 16x16): a chunk with no stitching neighbour on any side.
- **Inner corners** (top right 16x16): both sides stitch but the diagonal does not; each quarter at its own position (top left is the north-west notch).
- **The lower 32x32** is one patch of terrain with its outline: outer corners in the corners, edges along the border, fill inside.

![The water sheet cut into its pieces, and a lake drawn from them](../images/tiles/sheet_layout.png)

1. Single: the lone pond chunk has no stitching neighbour, so all four of its quarters come from here.
2. Inner corners: this quarter has water to the east and south but not to the south-east, so it draws the notch.
3. Outer corner: the north-west quarter of the lake's corner chunk.
4. Edge: a north quarter on the lake's top side.
5. Fill: a quarter with water on both sides and on the diagonal.

The middle two columns and rows are read with their halves swapped: west quarters take column x 16-23, east quarters x 8-15, north quarters y 32-39, south quarters y 24-31. So the inner 16x16 (x 8-23, y 24-39) must tile on its own without a seam, and so must the edge strips along their length.

![The middle of the forest sheet, and inside chunks drawing it crosswise](../images/tiles/sheet_swap.png)

1. North-west quarter of the inner 16x16; inside chunks draw it as their south-east quarter.
2. North-east quarter, drawn as the south-west one.
3. South-west quarter, drawn as the north-east one.
4. South-east quarter, drawn as the north-west one.

The [Aseprite Extension](Aseprite-Extension.md) draws test maps from a sheet while it is being drawn, with the same quarter picking.

## Variants

Each tile rolls one of its `textures` when resources load and keeps it until the next reload. Its other variants whose seam pixels match the rolled one mix in chunk by chunk, by weight. The seam pixels are columns 15, 16 and 31 and rows 0, 15, 31 and 32: the lines that meet the next chunk of the same tile. A variant that differs only away from those lines never cuts a tree at a chunk edge. Chunks next to another tile take only the variants that also match on every other quarter edge.

A sparser biome mixes plain ground sheets into `textures` by weight; they mix only where their seam pixels match. The shipped `snow.json` weighs its variants 5, 3, 3, 1 and more.

![Two snow sheets with their seam pixels shaded, and a snowfield mixing them](../images/tiles/variants.png)

1. The rolled sheet, here `snow.png`. Chunks on the border of the field, next to paper, draw only this one.
2. `snow6.png`: its seam pixels match `snow.png`, so it mixes into the inside chunks outlined on the map.
3. Seam pixels: columns 15, 16, 31 and rows 0, 15, 31, 32. Everything else may differ between variants.

## Fill pictures

An optional `<sheet>_fill.png` next to a sheet, sides a multiple of 8 (for example 64x64), replaces the fill quarters. It is laid out by world position, so it does not repeat every chunk. Variants with a fill picture do not mix with others.

![The deep frozen ocean sheet, its fill picture, and a sea drawn with both](../images/tiles/fill_picture.png)

1. `deep_frozen_ocean.png`: edges and corners still come from the sheet, as around the gap in the sea.
2. `deep_frozen_ocean_fill.png`, 64x64, covers 4x4 chunks. It starts at world chunk coordinates divisible by 4, wherever the sea itself starts.

## Where tiles meet

By default two different tiles meet with both edges drawn.

- **`stitch`**: a tile that lists another stays whole toward it and leaves the edge to the other. `horizontal` stitches only with neighbours to the west and east, `vertical` only north and south.
- **`flows_into`**: where the tile borders these, the outside of its edge art, past the drawn outline, shows their texture instead of paper. `snow.json` flows into `wanderers_journal:ice`. Where the tile also stitches with such a neighbour, its fill blends into the neighbour's in a dithered band 3 pixels deep on each side; every water tile does this with every other.
- **`shore`**: a tile with `"shore": {"water": ...}` stitches everything that water does not, except its `flows_into` tiles. The shipped beaches stitch oceans and rivers too, so the water draws its own rim over the sand. Shipped shores: `shore`, `rock_shore`, `snowy_beach`, `tide_pools`, and `lava_shore` for `wanderers_journal:lava`.

![Plains, sunflowers, snow and ice meeting](../images/tiles/meet_land.png)

1. Plains and snow do not stitch, so both draw their edges; the snow's outline runs along the seam.
2. Plains and sunflowers stitch each other, so the patch has no seam.
3. Snow flows into ice: past the snow's outline the ice shows instead of paper.

![A river reaching the sea, and a beach between the sea and plains](../images/tiles/meet_water.png)

1. The river and the sea stitch and flow into each other, so their fills blend in a dithered band.
2. The beach (`shore`) stays whole toward the sea and the plains.
3. The sea does not stitch the beach and draws its own rim on its side of the seam.
4. The plains do not stitch the beach either and draw their edge.

## Groups

`"groups": ["mymod:volcanic"]` adds the tile to a group. Wherever a tile is named (`stitch` keys, `flows_into`, `shore.water`), `#mymod:volcanic` means every tile of that group except the one naming it. A new ocean only lists `"groups": ["wanderers_journal:water"]`, stitches and flows into `#wanderers_journal:water`, and every shore and water tile meets it without edits.

Shipped groups:

| Group | Tiles |
| --- | --- |
| `wanderers_journal:water` | oceans, rivers, red meadow |
| `wanderers_journal:coast` | shores of the water |
| `wanderers_journal:nether_land` | Nether biomes |
| `wanderers_journal:sift` | The Sift biomes |

The shipped `shore.json`:

```json
{
  "groups": ["wanderers_journal:coast"],
  "shore": {"water": "#wanderers_journal:water"},
  "stitch": {"#wanderers_journal:water": "both"},
  "textures": [
    {"texture": "wanderers_journal:textures/tiles/overworld/water/shore.png"},
    {"texture": "wanderers_journal:textures/tiles/overworld/water/shore2.png"},
    {"texture": "wanderers_journal:textures/tiles/overworld/water/shore3.png"}
  ]
}
```

## Structure tiles

A tile whose texture path contains `/structures/` counts as a structure for notes on the [map paper](Map-Paper.md#notes).

Mods can declare the same fields from code, see [API: Map Tiles](API-Map-Tiles.md#tile-textures-from-code); a pack file for the same tile wins.

See also: [Biome Tiles](Biome-Tiles.md), [Map Paper](Map-Paper.md), [Aseprite Extension](Aseprite-Extension.md)
