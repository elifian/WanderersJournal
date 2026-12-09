# API

`dev.elifian.journal.common.api.JournalApi` is the entry point for other mods. Teams, map sharing, markers, block markers, rumours, the bestiary and finds are covered here; map tiles, journal data and journal sections have their own pages.

Examples use Minecraft 1.21.1 names. On 26.x, `ResourceLocation` is `Identifier` and `GuiGraphics` is `GuiGraphicsExtractor`; the API is otherwise the same.

Everything is registered during mod construction or common setup unless a method says otherwise. Methods that read or change world state run on the server thread.

## Overview

| Area | Methods | Page |
| --- | --- | --- |
| Map tiles | `registerTileProvider`, `rescan`, `tile`, `explored`, `explore`, `reveal`, `registerTileListener`, `overrideTile`, `tileOverride`, `registerTileTint`, `registerTileTextures`, `registerOverlay`, `clientMap`, `registerWorldWrap` | [API: Map Tiles](API-Map-Tiles.md) |
| Saved data | `registerJournalData`, `journalOwner` | [API: Journal Data](API-Journal-Data.md) |
| Journal UI | `registerSection`, `registerTabShape`, `registerBestiaryField`, `registerPhotoSource`, `registerFindCondition`, `registerRumorTrigger` | [API: Sections](API-Sections.md) |
| Teams and sharing | `registerTeamProvider`, `registerMapSharing` | below |
| Markers | `addMarker`, `removeMarker`, `markers`, `registerBlockMarker`, `markBlock`, `unmarkBlock`, `blockMarker` | below |
| Catalogs | `bestiaryEntry`, `discover`, `discovered`, `forget`, `finds`, `discoverFind`, `foundFinds`, `forgetFind` | below |
| Rumours | `tellRumor`, `forgetRumor`, `rumors`, `fireRumorTrigger` | below |

```mermaid
flowchart TD
    A["Mod construction, both sides: registerJournalData"] --> B["Construction or common setup: teams, map sharing, tile providers, block markers, photo sources, find conditions, rumour triggers"]
    B --> C["Client setup, client only: sections, tab shapes, bestiary fields, overlays, tile tints, tile textures"]
    C --> D["Datapacks load: find and rumour files use the registered conditions and triggers"]
    D --> E["World running, server thread: addMarker, markBlock, tellRumor, discover, explore"]
```

## Teams

A `TeamProvider` returns a team name for a player, or `null` for none. Out of the box the journal uses vanilla scoreboard teams.

```java
JournalApi.registerTeamProvider((server, player) -> Parties.partyName(server, player));
```

## Map sharing

With `modules.hearsay` on and `sharing.scope` at `team`, a player hears of the maps a `MapSharing` rule allows. Without registered rules `MapSharing.TEAMMATES` applies. A registered rule replaces it; with several, any rule that returns `true` shares.

```java
JournalApi.registerMapSharing((server, from, to) -> MapSharing.TEAMMATES.shares(server, from, to) || Alliances.allied(server, from, to.getUUID()));
```

`from` may be offline: the candidates are all players who ever joined. The rule runs on the server thread for every candidate once per `sharing.refresh` for each player, so keep it cheap. When a source stops sharing, its chunks leave the player's hearsay on the next refresh. Hearsay never changes what counts as explored.

## Markers

```java
UUID id = JournalApi.addMarker(level, player.getUUID(), MarkerTypeIds.HOUSE, "Camp", "mymod:camp", x, z, Visibility.TEAM);
JournalApi.removeMarker(server, id);
Collection<Marker> all = JournalApi.markers(server);
```

`addMarker` returns `null` when the same owner already has a marker with that tag within 8 blocks. `Marker` is a record with `id`, `type`, `label`, `dimension`, `x`, `z`, `owner`, `visibility`, `tag` and the rest of the marker state. `MarkerTypeIds` (`dev.elifian.journal.common.marker`) holds the built-in type ids, `Visibility` (same package) is `PRIVATE`, `TEAM` or `PUBLIC`.

## Block markers

Code rules work alongside [datapack rules](Block-Markers.md). Data rules are asked first, then code rules in registration order; the first answer wins. `markBlock`, `unmarkBlock` and `blockMarker` run on the server thread only, and all of it needs `modules.blockMarkers`.

```java
JournalApi.registerBlockMarker(ResourceLocation.fromNamespaceAndPath("mymod", "beacons"), BlockFilter.of(Blocks.BEACON), (level, pos, state, placer) -> new BlockMarkerSpec(MarkerTypeIds.FLAG, "Beacon", null, true));
UUID marker = JournalApi.markBlock(level, pos, MarkerTypeIds.HOUSE, "Town hall", Visibility.PUBLIC);
JournalApi.unmarkBlock(level, pos);
```

- `BlockFilter` is the cheap test every block change goes through, so it should stay narrow. `BlockFilter.of(Block...)` and `BlockFilter.of(TagKey<Block>)` build one.
- `BlockMarkerSpec(type, label, visibility, ownedByPlacer)`: `visibility` `null` takes the default; `ownedByPlacer` gives the marker to the placing player when there is one.
- `markBlock` marks a block that already stands, for example from a mod's own structure scan; the marker goes when the block is replaced. `blockMarker(level, pos)` returns a position's marker id.
- A label that starts with `§` followed by a lang key is shown in each player's language. Players cannot type `§`.

## Bestiary and finds

| Method | Returns |
| --- | --- |
| `bestiaryEntry(EntityType<?>)` | The page data, or `null` for a creature without a page |
| `discover(player, type)`, `forget(player, type)` | `true` when the page changed |
| `discovered(player)` | Ids of the player's open pages |
| `finds()` | Ids of every loaded find |
| `discoverFind(player, id)`, `forgetFind(player, id)` | `true` when the page changed |
| `foundFinds(player)` | Ids of the player's found finds |

## Rumours

On the server thread:

- `tellRumor(player, id)` returns `false` when rumours are off, the id is unknown, the player already holds it, or they are at `rumors.maxActive`.
- `forgetRumor(player, id)` removes one.
- `rumors(player)` lists the player's rumours as `Rumor` records with their true places.
- `fireRumorTrigger(player, predicate)` fires a mod's own trigger type, see [API: Sections](API-Sections.md#rumour-triggers).

See also: [API: Map Tiles](API-Map-Tiles.md), [API: Journal Data](API-Journal-Data.md), [API: Sections](API-Sections.md)
