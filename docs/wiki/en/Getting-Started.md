# Getting Started

What to install, how to get the journal, what it records on its own, and the default keys.

## Installing

The jar for the right loader and Minecraft version goes into `mods`, on the client and on the server.

| Minecraft | Loaders |
| --- | --- |
| 1.21.1 | NeoForge, Fabric |
| 26.1.2, 26.2, 26.3 | NeoForge, Fabric |
| 26.4 | Fabric |

On Fabric, Fabric API is required. Optional mods:

- [Exposure](https://www.curseforge.com/minecraft/mc-mods/exposure) (1.21.1): photographs open bestiary pages and go into the album, see [Photographs and Album](Photographs-and-Album.md).
- Locator Bar (1.21.1): markers show on its bar. On 26.x the vanilla Locator Bar shows them without another mod.

The journal also works on a server that does not have the mod, with fewer features: see [Client-Only](Client-Only.md).

## Crafting

**Wanderer's Journal**: a book and an empty map, shapeless.

Two more recipes use the journal:

- the journal and a compass give the same journal with the compass attached ([Compass](Compass.md));
- the journal and an empty map give a **Wanderer's Map Copy** and return the journal ([Map](Map.md#map-copies)).

**Prismatic Ink** is eight dyes of any colours and a glass bottle ([Drawing and Ink](Drawing-and-Ink.md)).

## What fills in by itself

The journal can lie anywhere in the inventory. Nothing has to be held in hand.

- **The map.** Twice a second, chunks within 9 chunks of the player are mapped, each as a tile for its biome, hills, peaks, water or structure. The radius and pace are server settings (`map.scanRadius`, `map.scanInterval`).
- **The minimap.** It shows in the top right corner while a journal is in the inventory.
- **Graves.** A death marker is placed where the player dies. The 8 newest are kept.
- **The bestiary.** The first time the player defeats a creature, it gets a page.
- **Team sharing.** With the default `team` knowledge, everyone on the player's scoreboard team draws into one map and sees the others on it.

Markers, lines, map scraps, finds and rumours come from the player or a datapack; their pages explain how.

## Opening the journal

`I` opens the journal from the inventory, `M` opens it on the map. Sections have tabs on the book edge; in any section the number keys `1` to `9` open the tabs on the right edge in order: map, bestiary, finds (when the server turns them on), album.

![The journal open on the map](../images/journal/overview.png)

1. Markers tab, see [Markers](Markers.md#the-markers-section).
2. Map search, see [Map](Map.md#search).
3. Scissors, see [Map Scraps](Map-Scraps.md).
4. Pen, see [Drawing and Ink](Drawing-and-Ink.md).
5. Centre button: the map follows the player again.
6. Section tabs: map, bestiary and album. The finds tab joins them once the server has finds.
7. Compass, see [Compass](Compass.md).

## Keys

Key mappings, listed under Wanderer's Journal in the vanilla controls screen:

| Key | Default | What it does |
| --- | --- | --- |
| Open journal | `I` | Open the journal from the inventory. |
| Open map | `M` | Open the journal on the map. |
| Toggle minimap | unbound | Show or hide the minimap. |
| New marker at your position | `N` | Open a new marker where the player stands. |
| Hide markers | `H` | Hide or show markers on the journal map. |

Inside the journal:

| Key | What it does |
| --- | --- |
| `1`-`9` | Open the right edge tabs in order. |
| Middle click on a marker | Make it the target, or stop. |
| Double click on the map | New marker at that spot. |

The map and pen keys (`C`, `Z`, `=`, `-`, `B`, `/`, arrows, `X`, and the pen keys `V`, `L`, `S`, `W`, `T`, `F`, `[`, `]`) are client settings, rebound under Map Keys and Drawing Keys; see [Map](Map.md#keys) and [Drawing and Ink](Drawing-and-Ink.md#keys).

## Settings

On NeoForge the screen is under Mods, Wanderer's Journal, Config. On Fabric the same screen opens from Mod Menu when it is installed. The Client tab holds the player's own settings; the Server tab holds the settings of the current world and is open only to operators and the singleplayer host. Every setting is listed in [Configuration](Configuration.md).

See also: [Map](Map.md), [Markers](Markers.md), [Multiplayer](Multiplayer.md)
