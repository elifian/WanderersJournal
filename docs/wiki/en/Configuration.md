# Configuration

Every client and server setting with its default, range and effect.

## Files and the settings screen

Both files live in `config/wanderers_journal/` and are picked up without a restart:

- `client.json5`: the player's own settings;
- `server.json5`: the settings of the server or singleplayer world.

The in-game screen edits the same values: on NeoForge from Mods, Wanderer's Journal, Config; on Fabric from Mod Menu. The Server tab is open to operators and the singleplayer host only; changes reach every player at once.

Times are in seconds. Old keys measured in ticks or milliseconds are migrated when the file loads.

![The settings screen](../images/config/screen.png)

1. Client and server settings.
2. Search by name or path.
3. A group.
4. A setting; hovering shows what it does and the default.
5. A value that changes on click.
6. A slider.
7. A typed value.
8. Back to the default; grey while the value is the default.

## Modules

`modules.<id>` turns a feature on or off. On the server it turns it off for everyone, and what was recorded is kept and comes back when it is on again. On the client it hides the feature for that player only.

| Id | Server | Client | Feature |
| --- | --- | --- | --- |
| `minimap` | `true` | `true` | The minimap and its key |
| `markers` | `true` | `true` | Hand-placed markers, the markers section, pins |
| `graves` | `true` | `true` | Grave markers where players die |
| `blockMarkers` | `true` | `true` | [Block markers](Block-Markers.md) |
| `teammates` | `true` | `true` | Teammates on the map beyond tracking range |
| `target` | `true` | `true` | Being led to a marker |
| `drawing` | `true` | `true` | The pen |
| `scraps` | `true` | `true` | [Map scraps](Map-Scraps.md) |
| `search` | `true` | `true` | Map search |
| `export` | `true` | `false` | Saving the map as a PNG |
| `hearsay` | `false` | `true` | Places others explored, drawn faded |
| `rumors` | `true` | `true` | [Rumours](Rumours.md) |
| `bestiary` | `true` | `true` | [Bestiary](Bestiary.md) |
| `finds` | `false` | `true` | [Finds](Finds.md) |
| `compass` | `true` | `true` | The [compass](Compass.md) attached to a journal |
| `album` | `true` | `true` | The [album](Photographs-and-Album.md) |

A feature shows when both the server and the client have it on.

Server details:

- `markers`, `graves`, `blockMarkers` off: those markers are kept and synced but hidden and cannot be edited or pinned. `blockMarkers` off also adds and removes nothing.
- `scraps` off: nothing can be torn, framed scraps show as plain items, torn chunks are not marked.
- `compass` off: no compass attaches; attached ones are hidden and kept.
- `album` off: the section is hidden and pages cannot change.

## Server

`config/wanderers_journal/server.json5`.

### map

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `knowledge` | `team` | `team`, `player`, `server`, `journal` | Who owns the explored map, see [Multiplayer](Multiplayer.md#who-owns-the-map) |
| `mergeOnJoin` | `true` | | Add a player's personal map to the team map when they join a team |
| `requireJournal` | `true` | | Only players carrying a journal explore |
| `scanRadius` | 9 | 1-32 | Chunks explored around a player |
| `chunksPerTick` | 4 | 1-64 | Chunk scans per server tick, shared by all players |
| `scanInterval` | 0.5 | 0.05-10 | Seconds between exploration passes around one player |
| `rescanInterval` | 600 | 60-86400 | Seconds after which a revisited chunk is scanned again |
| `hillRelief` | 10 | 1-128 | Height difference inside a chunk that draws it as hills |
| `peakRelief` | 32 | 1-256 | Height difference that draws a peak |
| `regionsPerTick` | 2 | 1-16 | Map regions sent to one player per tick |
| `saveInterval` | 30 | 5-600 | Seconds between map saves |
| `ignoredDimensions` | `[]` | | Dimensions that are never explored |

### markers

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `defaultVisibility` | `private` | `private`, `team`, `public` | Visibility of a new marker |
| `maxPerPlayer` | 256 | 1-100000 | Markers one player places by hand |
| `maxGraves` | 8 | 1-1000 | Grave markers kept per player |
| `blockLimit` | 512 | 0-100000 | Block markers one player owns; server block markers count together |
| `blockCheckInterval` | 5 | 0-3600 | Seconds between checks of up to 64 block markers; 0 turns checks off |
| `inkToCreate` | 16 | 0-100000 | Ink, in blocks of line, a hand-placed marker takes |
| `inkToRecolor` | 8 | 0-100000 | Ink a new marker colour takes |

### teammates

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `interval` | 0.5 | 0.05-60 | Seconds between teammate position updates |

### sharing

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `scope` | `team` | `team`, `everyone` | Whose maps a player hears of |
| `radius` | 0 | 0-4096 | Chunks around a player where hearsay shows; 0 is everywhere |
| `maxMaps` | 32 | 1-1024 | Most maps of others one player hears of |
| `refresh` | 30 | 5-600 | Seconds between checks of who shares with whom |

### finds

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `scanTime` | 2 | 0.05-60 | Seconds a find has to stay in a spyglass view to be recorded |

### album

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `maxEntries` | 256 | 1-512 | Pages per album |
| `maxText` | 512 | 16-512 | Characters per page |

### drawing

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `maxStrokesPerPlayer` | 128 | 1-100000 | Lines one player keeps |
| `maxPointsPerStroke` | 512 | 2-4096 | Points a line keeps after smoothing |
| `ink` | `dye` | `dye`, `free` | `dye` spends loaded ink; `free` ignores ink for lines and markers |
| `blocksPerDye` | 256 | 1-100000 | Blocks of line one dye adds |
| `multiDyeMultiplier` | 8 | 1-1000 | Dyes one Prismatic Ink bottle is worth |
| `prismaticDyeing` | `true` | | Prismatic Ink dyes sheep, tamed wolves and cats, and coloured blocks |

### scraps

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `maxSize` | 1024 | 16-4096 | Longest side of a scrap in blocks |
| `requireJournal` | `true` | | Tearing needs a journal in the inventory |
| `afterTearing` | `none` | `none`, `mark` | `mark` tears the chunks out of the shared map until explored again |
| `cooldown` | 1 | 0-600 | Seconds between two scraps |
| `maxTornChunks` | 65536 | 1024-262144 | Torn chunks one map keeps marked; past it the oldest heal |
| `pasteBack` | `true` | | Right-clicking a scrap onto a journal pastes it back |

### rumors

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `maxActive` | 8 | 1-256 | Rumours one player holds, counting those looked for |
| `lookupRange` | 10240 | 256-30000 | Farthest distance in blocks a place is looked for |
| `lookupTimePerTick` | 0.001 | 0.001-0.02 | Seconds per tick all rumour searches may take on the server thread |
| `generateStarts` | `true` | | A structure search may generate structure starts of one chunk per tick, as `/locate` does |

## Client

`config/wanderers_journal/client.json5`. Colours are `#RRGGBB`.

### general

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `clientOnlyMode` | `auto` | `auto`, `off` | On a server without the mod: `auto` keeps a local map, `off` turns the journal off there ([Client-Only](Client-Only.md)) |

### map

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `zoomStep` | 1.15 | 1.01-2 | Zoom per mouse wheel notch |
| `minScale` | 0.0625 | 0.01-1 | Screen pixels per block, zoomed out fully |
| `maxScale` | 8 | 1-64 | Screen pixels per block, zoomed in fully |
| `defaultScale` | 1 | 0.01-64 | Screen pixels per block of a newly opened journal |
| `minChunkPixels` | 4 | 1-32 | Smallest chunk size on screen before neighbours merge into a coarser tile |
| `regionCacheLimit` | 4096 | 16-16384 | Regions of 32x32 chunks kept in memory per dimension |
| `panStep` | 32 | 4-512 | Screen pixels per press of a pan key |
| `hearsayFade` | 0.5 | 0-1 | How faded hearsay is drawn; 0 draws it like explored land |
| `exportMaxSize` | 4096 | 512-16384 | Longest side of a saved map picture, in pixels |
| `exportFrameTime` | 0.002 | 0.001-0.05 | Seconds per frame spent drawing a saved picture |

### minimap

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `shown` | `true` | | Show the minimap; the minimap key switches it too |
| `requiresJournal` | `true` | | Show it only while a journal is in the inventory |
| `biomeName` | `true` | | Name each biome the player enters |
| `corner` | `top_right` | `top_left`, `top_right`, `bottom_right`, `bottom_left` | Anchor corner |
| `widthPercent` | 32.6 | 8-90 | Width, percent of the GUI height |
| `heightPercent` | 20.7 | 6-90 | Height, percent of the GUI height |
| `offsetXPercent` | 0.75 | 0-100 | Distance to the side edge, percent of the GUI height |
| `offsetYPercent` | 0.75 | 0-100 | Distance to the top or bottom edge |

### teammates, markers, locatorBar, target, compass

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `teammates.iconScale` | 1 | 0.25-4 | Size of teammate icons |
| `teammates.nameScale` | 0.75 | 0-2 | Size of teammate names; 0 hides them |
| `markers.alwaysShowNames` | `false` | | Write every marker name under its icon on the journal map |
| `locatorBar.markers` | `true` | | Draw markers on the Locator Bar |
| `locatorBar.range` | 1000 | 16-100000 | Farthest marker drawn there, in blocks |
| `target.arriveDistance` | 8 | 1-256 | Blocks from the target at which leading stops |
| `target.showDistance` | `true` | | Write the distance by the minimap arrow |
| `compass.hideOverSections` | `true` | | Leave the compass out of sections whose buttons it would cover |

### bestiary, bestiaryInk, finds

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `bestiary.sort` | `name` | `name`, `newest`, `danger` | Order of the contents |
| `bestiary.hideUnknown` | `false` | | Leave unstudied creatures out of the contents |
| `bestiaryInk.danger` | `false` | | Draw danger skulls in journal ink |
| `bestiaryInk.health` | `false` | | Draw the health heart in journal ink |
| `bestiaryInk.attack` | `false` | | Draw the attack icon in journal ink |
| `bestiaryInk.drops` | `false` | | Draw dropped items in journal ink |
| `finds.sort` | `name` | `name`, `newest` | Order of the contents |
| `finds.hideUnknown` | `false` | | Leave unfound finds out of the contents |
| `finds.spyglassFocus` | `true` | | Zoom the spyglass in a little on something still to find |
| `finds.spyglassName` | `true` | | Write the find's name in the spyglass while it is recorded |

The journal's own sort and filter buttons change the same values.

### chapters

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `style` | `hatch` | `hatch`, `vivid_hatch`, `color` | How bestiary and finds chapters are told apart |
| `colors` | `#8B3A3A,#4E7A45,#3F5F8A,#B08A2E,#7A4E8A,#3F7F7F` | | Colours of the `color` style, taken in turn |
| `hatches` | empty | | Hatch textures (32x16) for the hatch styles; empty uses each chapter's own |
| `barHeight` | 12 | 6-24 | Chapter bar height in pixels |

### scraps

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `selectionColor` | `#8B3A3A` | | Scissors selection colour |
| `blockedColor` | `#C0392B` | | Colour of a selection over torn chunks |
| `selectionFill` | 0.15 | 0-1 | Opacity of the selection fill |
| `snapToChunks` | `true` | | Cut along chunk borders; off cuts along blocks |
| `tornOpacity` | 0.85 | 0-1 | Opacity of the torn mark on the map |
| `pictureSize` | 1024 | 64-4096 | Longest side of a framed scrap picture, in pixels |
| `pictureCache` | 32 | 4-1024 | Framed pictures kept drawn |
| `frameSize` | 0.75 | 0.25-1 | Share of the frame the scrap covers |
| `joinFrames` | `true` | | Join scraps in neighbouring frames |
| `joinGap` | 1 | 0-4 | Empty wall blocks allowed between joined frames |

### rumors

| Key | Default | Effect |
| --- | --- | --- |
| `showCircle` | `true` | Draw the dashed circle; off leaves only the question mark |

### parchment

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `shown` | `true` | | Decorate unexplored paper |
| `bleed` | `true` | | Ink bleeds from explored chunks |
| `wear` | `true` | | Stains, scuffs and creases |
| `backdrop` | `true` | | Dimension motifs |
| `backdropDensity` | 0.5 | 0-1 | How often motifs appear |
| `notes` | `true` | | Handwritten notes |
| `notesDensity` | 0.5 | 0-1 | How often notes appear |
| `notesBiomeChance` | 0.25 | 0-1 | Share of notes that speak of the nearest explored biome |
| `notesEvents` | `true` | | Notes near a death marker, rumour or structure speak of it |
| `minCellPixels` | 4 | 0-64 | Smallest map cell, in pixels, that still shows decorations |

### interface

| Key | Default | Range | Effect |
| --- | --- | --- | --- |
| `hoverLift` | 10 | 0-50 | Percent a button grows under the pointer |
| `hoverRise` | 0.16 | 0.001-2 | Seconds to pop up |
| `hoverFall` | 0.22 | 0.001-2 | Seconds to settle back |
| `pressSquish` | 35 | 0-90 | Percent a pressed button squashes |
| `pressTime` | 0.2 | 0.001-2 | Seconds to spring back |
| `tabPull` | 0.18 | 0.001-2 | Seconds a tab slides |
| `tooltipSize` | 100 | 50-200 | Size of journal tooltips, percent |
| `font` | `wanderers_journal:pixel` | any typeface id | Lettering of the journal, tooltips, toasts and map labels |

### mapKeys, drawingKeys

Listed in [Map](Map.md#keys) and [Drawing and Ink](Drawing-and-Ink.md#keys).

See also: [Commands](Commands.md), [Multiplayer](Multiplayer.md)
