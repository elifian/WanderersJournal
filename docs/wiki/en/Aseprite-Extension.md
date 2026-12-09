# Aseprite Extension

An Aseprite extension that draws test maps from the tile sheet open in the editor and redraws them on every stroke. It picks quarters the way the journal map does, so the artist sees corners, edges, the swapped middle and the fill working together without loading the game. It is meant for anyone drawing tile sheets for a resource pack or a modpack; the layout itself is on [Tile Textures](Tile-Textures.md).

## Installing

The extension lives in `docs/tools/aseprite/` of the mod's repository: `package.json`, `wj_autotile_plugin.lua` and `wj_autotile_preview.lua`.

1. Zip the three files so that `package.json` sits at the root of the archive, not inside a folder.
2. Rename the archive to `wj-autotile-preview.aseprite-extension`.
3. Open it with Aseprite (double click), or in Aseprite go to **Edit > Preferences > Extensions > Add Extension** and pick the file.

The extension appears in the list as "Wanderer's Journal autotile preview" 1.0.0. `package.json` names no minimum Aseprite version.

The command is **View > WJ Autotile Preview**. It has no default key; one can be bound in **Edit > Keyboard Shortcuts**. With the environment variable `WJ_PREVIEW_AUTORUN=1` set, Aseprite opens the preview on its own as soon as the first sprite is open.

## The sheet it expects

The preview takes any sprite of 4x6 quarters: the width divisible by 4 and the height 1.5 times the width. The mod's sheets are 32x48 with 8x8 quarters, laid out as described in [Sheet layout](Tile-Textures.md#sheet-layout). Only frame 1 is drawn, flattened.

Other files next to the sheet are picked up by name, as in the mod:

- `<sheet>_fill.png` replaces the fill quarters, see [Fill pictures](Tile-Textures.md#fill-pictures);
- `<sheet>2.png`, `<sheet>3.png` and other names that differ only by trailing digits are the sheet's variants for the Seams view, see [Variants](Tile-Textures.md#variants).

A file that is also open in a tab is read from the tab, so unsaved edits to a fill picture or a variant show up at once.

## The window

The command opens a small "WJ autotile preview" window near the bottom right corner of Aseprite. It does not block the editor: the artist keeps drawing and the preview redraws after every change to the sheet or to the neighbour sheet. Switching to another tab with a sheet of the right proportions moves the preview to that sheet; a tab with any other picture leaves the last sheet in place.

The window can be resized to zoom. The preview is scaled to fit, in steps that keep every sheet pixel the same number of screen pixels; when the window is smaller than the preview, it shrinks unevenly.

Under the picture, from left to right; only `_fill` carries a label:

| Control | Default | What it does |
| --- | --- | --- |
| Map | Shapes | Test map to draw: Shapes, Coast, Neighbour or Seams |
| Neighbour | No neighbour | Another open sheet drawn on the `n` cells of the Neighbour map; the list holds every other open tab with sheet proportions, by file name |
| `_fill` | on | Draws fill quarters from `<sheet>_fill.png` when it exists |
| Colour | 240, 225, 200 | Paper colour behind the tiles |

## Test maps

Every map is a grid of chunks, each drawn from 2x2 quarters. A cell counts only cells with the same symbol as its own tile, so the sheet meets everything else with its edges drawn.

![The snow sheet and the Shapes map drawn from it](../images/aseprite/shapes.png)

1. The active sheet, here `snow.png`.
2. A lone chunk: all four quarters come from the single piece.
3. A one chunk hole in a block: the quarters around it draw the inner corners.
4. A ring around a lone chunk: edges, outer corners and the single piece side by side.
5. Paper: cells with no tile take the colour from the paper control.

- **Shapes**: lone chunks, lines, diagonals, blocks, rings and holes, so every piece of the sheet appears.
- **Coast**: two large irregular areas with ragged outlines and a few lone chunks, for how the edges read over a long shore.
- **Neighbour**: the active sheet on `#` cells and the neighbour sheet on `n` cells, in blocks, stripes, a checkerboard and frames.

![The Neighbour map with grass as the active sheet and water as the neighbour](../images/aseprite/neighbour.png)

1. Grass, the active sheet.
2. Water, picked in the Neighbour list. Each sheet draws its full edge toward the other.
3. A checkerboard: chunks that touch only at corners do not join, so each draws its single piece.

With "No neighbour", or a neighbour of another size, the `n` cells stay paper. The neighbour's own `_fill.png` is used too when `_fill` is on.

The fill picture is laid by quarter position from the top left of the map, not by world position as in the game, and is used only when both its sides are multiples of the quarter size.

## Seams

The Seams view shows the sheet itself with marks on the pixels where it differs from its variants. It compares only pixels on quarter edges; a pixel counts as different when its red, green, blue and alpha differences add up to more than 24 and at least one of the two pixels is not transparent.

![The End island sheet and its Seams view against end_island2](../images/aseprite/seams.png)

1. Red: the variant differs on a chunk seam (columns 15, 16, 31, rows 0, 15, 31, 32), so it never mixes with this sheet.
2. Orange: it differs only on other quarter edges, so it mixes into inside chunks but not into chunks next to other tiles.

A line at the bottom of the window sorts the variants into three lists:

- **Everywhere**: no differing pixels on quarter edges; the variant mixes anywhere.
- **Inside**: differences only on quarter edges off the chunk seams, with the pixel count.
- **Never**: differences on chunk seams with the pixel count, `(size)` for a variant of another size, `(_fill)` when the sheet or the variant has a fill picture.

Marks from all variants are drawn over one picture; transparent pixels show the dark window background. The Neighbour, `_fill` and paper controls do not change this view. The variants are looked up in the folder of the saved sheet file.

## Messages

- "Open a tile sheet (4x6 quarters, e.g. 32x48)": the active tab was not a sheet when the window opened and no sheet tab has been activated since, or the previewed tab was closed.
- "Sheet must be 4x6 quarters (e.g. 32x48), this one is WxH": the sheet was resized to other proportions while previewed.

## What it does not show

The preview follows the quarter picking only. `stitch`, `flows_into`, shores, the dithered blend between stitched tiles, variant mixing on the test maps and the parchment texture of the map paper are not drawn; the journal itself or the figures on [Tile Textures](Tile-Textures.md#where-tiles-meet) show those.

## Batch mode

Without the UI the script renders one map to a file:

```
aseprite -b sheet.png --script-param out=preview.png --script wj_autotile_preview.lua
```

| Parameter | Default | Meaning |
| --- | --- | --- |
| `out` | `preview.png` | Output file |
| `map` | `Shapes` | Shapes, Coast, Neighbour or Seams |
| `neighbour` | none | Path of the neighbour sheet for the Neighbour map |

In batch mode `_fill` is always on and the paper has its default colour. The Seams map prints its status line to the console.

See also: [Tile Textures](Tile-Textures.md), [Biome Tiles](Biome-Tiles.md)
