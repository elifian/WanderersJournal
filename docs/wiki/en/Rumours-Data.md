# Rumours Data

Rumour files: what a rumour points at, where it is looked for and what tells it.

## Files

`data/<ns>/wanderers_journal/rumors/<path>.json`; the path is the rumour id. `/reload` swaps them at once.

```json
{
  "target": {"type": "structure", "id": "#minecraft:village"},
  "dimension": "minecraft:overworld",
  "radius": 160,
  "label": "A village beyond the hills",
  "source": "Heard from a cartographer",
  "visibility": "private",
  "min_distance": 256,
  "max_distance": 2048,
  "weight": 1,
  "expires": 10,
  "triggers": [
    {"type": "villager_trade", "profession": "minecraft:cartographer", "chance": 0.25},
    {"type": "item_use", "item": "minecraft:paper", "consume": true},
    {"type": "advancement", "id": "minecraft:story/enter_the_nether"}
  ]
}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `target` | object | required | What the rumour is about, see below |
| `dimension` | id | `minecraft:overworld` | Where to look; distances from another dimension are scaled like a portal trip |
| `radius` | integer 8-4096 | 128 | Circle radius; the true place lies within 0.7 of it from the centre |
| `marker` | marker type id | `wanderers_journal:rumor` | Icon in the centre |
| `label` | lang key or text | none | Rumour name |
| `source` | lang key or text | none | Extra tooltip line |
| `visibility` | `private`, `team`, `public` | `private` | Who besides the owner sees it |
| `min_distance` | integer | 0 | Nearest distance in blocks from the player |
| `max_distance` | integer | none | Farthest distance; never past `rumors.lookupRange` |
| `weight` | integer, at least 1 | 1 | Pick weight when one action fires several rumours |
| `expires` | integer, at least 1 | none | In-game days until the rumour goes |
| `triggers` | list | `[]` | What tells it |

Places the player's map already knows never count.

## Targets

| Type | Fields |
| --- | --- |
| `structure` | `id`: structure id or `#tag` |
| `biome` | `id`: biome id or `#tag` |
| `positions` | `positions`: list of `[x, z]`; the nearest fitting one is taken |

## Triggers

Each trigger takes `chance` from 0 to 1, default 1.

| Type | Fields | Fires on |
| --- | --- | --- |
| `advancement` | `id` | Completing the advancement |
| `item_use` | `item` (id or `#tag`), `consume` (`false`) | Using the item; with `consume` one is used up instead of its normal use |
| `villager_trade` | `profession`, `entity` (id or `#tag`), both optional | A trade with a matching villager or trader |

Mods add trigger types, see [API: Sections](API-Sections.md#rumour-triggers).

## The built-in pack

The seven shipped rumours live in the datapack `wanderers_journal:vanilla_rumors`, enabled by default, with ids `wanderers_journal:village`, `outpost`, `monument`, `mansion`, `ancient_city`, `fortress` and `mushroom_fields` (listed in [Rumours](Rumours.md#where-they-come-from)). The shipped `outpost.json`:

```json
{
  "target": {"type": "structure", "id": "minecraft:pillager_outpost"},
  "label": "rumor.wanderers_journal.outpost",
  "source": "rumor.wanderers_journal.outpost.source",
  "radius": 192,
  "min_distance": 384,
  "max_distance": 4096,
  "expires": 20,
  "triggers": [
    {"type": "villager_trade", "chance": 0.2, "profession": "minecraft:cartographer"},
    {"type": "advancement", "id": "minecraft:adventure/voluntary_exile"}
  ]
}
```

- `/datapack disable "wanderers_journal:vanilla_rumors"` turns them off.
- To change one, a file goes to the same path, `data/wanderers_journal/wanderers_journal/rumors/<id>.json`, in another datapack loaded after it: `/datapack enable "file/<pack>" after "wanderers_journal:vanilla_rumors"`.

## How the search works

The place is looked for on a separate thread, outward from the player, using world generation data only. The server thread confirms what it found within `rumors.lookupTimePerTick` per tick. With `rumors.generateStarts` on, a never generated chunk may get its structure starts generated, one chunk per tick, as `/locate` does; a rare structure across unexplored land can take tens of seconds. With it off, fewer places are found in unexplored land. A rumour without a place is dropped, and that trigger is ignored for five minutes for that player.

![How the circle is placed](../images/rumours/search.png)

1. The player when the rumour is told.
2. `min_distance`.
3. `max_distance`, never past `rumors.lookupRange`. The place is looked for in the ring between, nearest first.
4. The place found. The faint dotted circle around it shows how far the circle's centre may move: 0.7 of the radius.
5. The circle drawn on the map.

See also: [Rumours](Rumours.md), [Commands](Commands.md#rumours)
