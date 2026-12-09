# Client-Only

Using the journal on a server that does not have the mod.

## How it works

The journal works on a server without the mod, whether it runs Fabric, NeoForge or vanilla. Nothing is sent to that server. The journal maps the chunks the game loads and keeps the map, markers and lines on the player's computer in `wanderers_journal/local/<server>` in the game folder. The journal opens with its key; no item is needed.

Client `general.clientOnlyMode` set to `off` keeps the journal off on such servers. A NeoForge or Fabric server with the mod still turns away players without it.

Markers and lines follow server rules here too, with the limits from `server.json5` on the player's computer: `markers.maxPerPlayer`, `drawing.maxStrokesPerPlayer` and `drawing.maxPointsPerStroke`, at most 7 pinned markers, the same label cleaning and line smoothing.

## What works

| Feature | Client-only |
| --- | --- |
| Map, minimap, biome names, search, picture export | Yes |
| Markers, pins, lines, compass target | Yes, for that player only |
| Ink | Free |
| Team and public markers and lines, hearsay, map copies | No |
| Bestiary, finds, photographs, album, scraps, rumours | No |
| Structure and mod markers, server settings | No |
| The journal and Prismatic Ink | Hidden from the creative menu |

See also: [Multiplayer](Multiplayer.md), [Configuration](Configuration.md#client)
