# Map

How the journal map is explored and drawn, moving around it and searching it, the minimap, saving the map as a picture, and map copies.

## Exploring

While a journal is in the inventory, the server scans the chunks within `map.scanRadius` (9) chunks of the player every `map.scanInterval` (0.5) seconds and draws each one as a tile. A chunk the player comes back to is scanned again after `map.rescanInterval` (600) seconds. Dimensions listed in `map.ignoredDimensions` are never explored.

A tile shows what the chunk mostly is: its biome, water, a beach or shore, a ravine, lava, or a structure piece such as a village street or a Nether fortress wall. In the Overworld a chunk whose surface varies by `map.hillRelief` (10) blocks or more, or whose average surface lies 30 blocks or more above sea level, is drawn as hills; `map.peakRelief` (32) blocks of relief or 55 above sea level make a peak. Pack makers decide which tile a biome gets, see [Biome Tiles](Biome-Tiles.md).

Who owns the explored map depends on the server setting `map.knowledge`: the player's team (default), the player alone, everyone, or the journal book itself. See [Multiplayer](Multiplayer.md).

With `map.requireJournal` off, players explore without carrying a journal. With `journal` knowledge a journal is always needed.

## Moving around

- The mouse wheel zooms, dragging moves the map.
- The centre button (`C`) makes the map follow the player again. The map remembers its zoom.
- `=` and `-` zoom, the arrow keys move the map by `map.panStep` (32) screen pixels.
- `B` hides the biome highlight that a click on the Biomes line of a bestiary page puts on the map.

## Search

The magnifier in the top left corner of the map, or `/`, slides out a search field. It takes a biome or a structure, such as `desert` or `village`.

| Syntax | Matches |
| --- | --- |
| `word` | names containing the word |
| `@mod` | everything from that mod |
| `#text` | biomes in a tag whose id contains the text |
| `-word` | leaves out matches of the word |
| `a \| b` | either |

Explored chunks of a matching biome are shaded and outlined, and each structure found gets one box. Enter centres the map on the next match, nearest first; Shift+Enter goes back. Only what the journal already knows is searched. Escape or the magnifier closes the field and clears the marks.

![Searching the map for birch](../images/map/search.png)

1. The search field.
2. Explored chunks of a matching biome.

## Minimap

The minimap shows the map around the player and writes the name of each new biome they enter. It is anchored to the top right corner by default; with the chat open it can be dragged anywhere. The toggle key is unbound by default. Its corner, size and offsets are the client settings `minimap.corner`, `minimap.widthPercent`, `minimap.heightPercent`, `minimap.offsetXPercent` and `minimap.offsetYPercent`.

With `minimap.requiresJournal` on (default), it shows only while a journal is in the inventory.

![The minimap](../images/map/minimap.png)

1. The player.
2. Arrow toward the marker chosen with [Lead me there](Markers.md#lead-me-there); while the marker is off the minimap, the arrow stays at its edge.
3. Distance to that marker.
4. Name of the biome the player has just entered.

## Saving the map as a picture

The download button draws everything the journal holds of the current dimension into a PNG under `wanderers_journal/maps` in the game folder, named after the world, the dimension and the time. The picture holds tiles, lines and markers.

The button is hidden by default; the client setting `modules.export` shows it.

- The longest side is at most `map.exportMaxSize` (4096) pixels. A map larger than that at 32 blocks per pixel is cut around the player.
- The picture is drawn over several frames, `map.exportFrameTime` (0.002) seconds per frame, with a toast showing progress. It is written as `<name>.png.part` and renamed when done, so a picture cut short by leaving the world never looks finished.

## Map copies

Crafting the journal with an empty map gives a **Wanderer's Map Copy** signed with the player's name; the journal comes back. The copy carries the map that journal draws into (personal, team or the book's). Another player right-clicks with it to add those places to their own map, and the copy is used up. A copy of the map the player already draws into does nothing.

## Worn paper

Unexplored paper is not blank. Ink bleeds a little from explored chunks, there are stains, scuffs and fold creases, sparse motifs of the dimension (waves in the Overworld, smouldering clouds in the Nether, stars in the End) and now and then a short handwritten note. All of it depends on the position alone and says nothing about the world. Each part has its own switch under `parchment.*` in [Configuration](Configuration.md#client); pack makers change the art in [Map Paper](Map-Paper.md).

## Keys

Rebind these in the client settings under Map Keys (`mapKeys.*`). A key is written by name, such as `c`, `up` or `f5`; empty means no key.

| Setting | Default | Action |
| --- | --- | --- |
| `mapKeys.center` | `c` | Follow the player |
| `mapKeys.scissors` | `z` | Scissors, see [Map Scraps](Map-Scraps.md) |
| `mapKeys.zoomIn` | `=` | Zoom in |
| `mapKeys.zoomOut` | `-` | Zoom out |
| `mapKeys.biomes` | `b` | Hide biome highlights |
| `mapKeys.search` | `/` | Search |
| `mapKeys.panUp`, `panDown`, `panLeft`, `panRight` | arrows | Move the map |

See also: [Markers](Markers.md), [Drawing and Ink](Drawing-and-Ink.md), [Multiplayer](Multiplayer.md)
