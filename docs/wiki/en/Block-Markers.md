# Block Markers

Rules that give a placed block a map marker, like a banner on a vanilla map. The mod ships no rules, so nothing happens until a datapack or a mod adds one. The server switch is `modules.blockMarkers`.

## Rule files

`data/<ns>/wanderers_journal/block_markers/<path>.json`; the path is the rule id.

```json
{
  "block": ["minecraft:lodestone", "#minecraft:banners"],
  "properties": {},
  "marker": "wanderers_journal:flag",
  "label": "Waypoint",
  "label_from": "custom_name",
  "visibility": "team",
  "owner": "placer"
}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `block` | id or `#tag`, string or list | required | Blocks the rule matches |
| `properties` | map of strings | `{}` | Block state values required, such as `"lit": "true"` |
| `marker` | marker type id | required | See [Journal Look](Journal-Look.md#marker-types) |
| `label` | text, up to 48 characters | none | Marker text |
| `label_from` | `none`, `block_name`, `custom_name` | `none` | `block_name` shows the block name in each player's language; `custom_name` takes the name from a renamed item, else `label` |
| `visibility` | `private`, `team`, `public` | see below | A player's marker gets `markers.defaultVisibility`, a server marker is public |
| `owner` | `server`, `placer`, `placer_only` | `server` | `placer` is the player whose item use placed the block, else the server; `placer_only` makes no marker when no player placed it |

## Behaviour

- Only block changes after the rule loaded count. Blocks that already stand are never scanned, and world generation is not a change.
- A matching block gets a marker when its position has none. Datapack rules are asked first, in id order, then mod rules; the first that answers wins.
- The marker stays while the same block stands, even if `properties` stop matching (a furnace going out keeps it), and goes when another block replaces it. A piston carries the marker along.
- Markers are checked when their chunk loads, and up to 64 at a time every `markers.blockCheckInterval` (5) seconds. A check removes the marker of a missing block or of a rule that no longer accepts it, and updates a label the rule now gives differently unless a player edited it.
- Block markers carry the tag `block:<x>,<y>,<z>`. They count toward `markers.blockLimit` (512), not `markers.maxPerPlayer`. A deleted one comes back when the block changes again and a rule still matches.

Rules from code and `markBlock` for blocks that already stand: [API](API.md#block-markers).

See also: [Markers](Markers.md), [Data Files](Data-Files.md)
