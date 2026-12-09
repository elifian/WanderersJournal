# Multiplayer

Who owns the explored map, how teams share it, teammates on the map, hearsay from other players' maps, and map copies.

## Who owns the map

The server setting `map.knowledge` decides:

| Value | The map belongs to |
| --- | --- |
| `team` (default) | the player's scoreboard team; without a team, the player |
| `player` | the player alone |
| `server` | everyone on the server |
| `journal` | the journal book; whoever uses a book reads and fills its map, with its private markers and lines |

With `journal`, a player uses the journal they opened last while it is in their inventory, otherwise the first one; without a journal nothing is explored. When a server switches to `journal`, each player's first book gets their personal and team map and their private markers and lines, once.

With `map.mergeOnJoin` on (default), a player's personal map is added to the team map when they join a team. It is ignored with `journal` knowledge.

```mermaid
flowchart LR
    P["Player explores a chunk"] --> K{"map.knowledge"}
    K -->|"team"| T["Team map; without a team, the player's own"]
    K -->|"player"| O["The player's own map"]
    K -->|"server"| S["One map for everyone"]
    K -->|"journal"| J["Map of the journal book in use"]
    T -.->|"modules.hearsay"| H["Faint on the maps of players within sharing.scope"]
    O -.->|"modules.hearsay"| H
```

## Teams

Teams are vanilla scoreboard teams (`/team`). Other mods can supply teams through the API ([API](API.md#teams)).

Teammates show on the map and the minimap far beyond the normal tracking range. Their positions update every `teammates.interval` (0.5) seconds. Client settings `teammates.iconScale` (1) and `teammates.nameScale` (0.75, 0 hides names) size them.

![A teammate on the map](../images/multiplayer/teammate.png)

1. A teammate with their name.
2. The player.

## Markers and lines

Each marker and line is private, team or public. New markers start with `markers.defaultVisibility` (`private`). See [Markers](Markers.md#who-sees-it).

## Hearsay

With the server's `modules.hearsay` on (off by default), places explored by other players but not by this one show faintly on the map, as if someone had told the player about them, and draw in full once they go there. With `team` knowledge the team map itself is drawn this way: only chunks the player saw are drawn in full. With `server` knowledge the map is everyone's anyway and nothing changes.

| Server setting | Default | Effect |
| --- | --- | --- |
| `sharing.scope` | `team` | `team`: teammates and whoever mods allow; `everyone`: every player who ever joined |
| `sharing.radius` | 0 (0-4096) | Chunks around the player where hearsay shows; 0 shows it everywhere. With a limit, other dimensions show none |
| `sharing.maxMaps` | 32 (1-1024) | Most maps of other players one player hears of |
| `sharing.refresh` | 30 (5-600) | Seconds between checks of who shares with whom |

Client setting `map.hearsayFade` (0.5) sets how faded hearsay is drawn; 0 draws it like explored land. Client `modules.hearsay` off hides it for that player only.

Hearsay never changes what counts as explored: biome search, rumours and scraps use the player's own map.

## Map copies

A [map copy](Map.md#map-copies) hands the player's explored map to someone who does not share it. They right-click with it and the places join their map.

See also: [Configuration](Configuration.md#server), [Client-Only](Client-Only.md)
