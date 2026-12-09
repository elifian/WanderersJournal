# Finds Data

Find files add pages to the Finds section: plants, structures, creatures or places recorded through a spyglass.

## Files

`data/<ns>/wanderers_journal/finds/<path>.json`; the find id is `<ns>:<path>`. The shipped `rose_bush.json`:

```json
{
  "kind": "wanderers_journal:plants",
  "blocks": ["minecraft:rose_bush"],
  "description": "find.minecraft.rose_bush.description",
  "picture": [
    {"pos": [0, 0, 0], "state": {"Name": "minecraft:grass_block", "Properties": {"snowy": "false"}}},
    {"pos": [0, 1, 0], "state": {"Name": "minecraft:rose_bush", "Properties": {"half": "lower"}}},
    {"pos": [0, 2, 0], "state": {"Name": "minecraft:rose_bush", "Properties": {"half": "upper"}}}
  ]
}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `kind` | id | required | Chapter; its name is the lang key `journal.wanderers_journal.finds.kind.<ns>.<path>` |
| `name` | lang key | generated | Page name |
| `description` | lang key | none | Page text |
| `blocks` | ids or `#tags` | `[]` | Blocks that count as this find |
| `structures` | structure ids | `[]` | Structures that count |
| `entities` | ids or `#tags` | `[]` | Creatures that count |
| `conditions` | list | `[]` | Conditions that must all hold |
| `picture` | list of blocks, or a structure template id | `[]` | The page picture |

A find needs at least one of `blocks`, `structures`, `entities` or `conditions`. A find with only `conditions` is a **place**: it matches wherever the spyglass view stops and the conditions hold.

Shipped kinds: `wanderers_journal:plants` and `wanderers_journal:structures`.

## Pictures

- A list of `{"pos": [x, y, z], "state": {"Name": ..., "Properties": {...}}}` places blocks.
- A string is a structure template id, such as `minecraft:village/plains/houses/plains_small_house_1`. Up to 4096 blocks are drawn; air, structure voids and jigsaw blocks are left out.

The shipped `village.json`:

```json
{
  "kind": "wanderers_journal:structures",
  "name": "find.minecraft.village",
  "structures": ["minecraft:village_plains", "minecraft:village_desert", "minecraft:village_savanna", "minecraft:village_snowy", "minecraft:village_taiga"],
  "picture": "minecraft:village/plains/houses/plains_small_house_1"
}
```

## Conditions

```json
"conditions": [
  {"type": "biome", "biomes": ["#minecraft:is_forest"]},
  {"type": "time", "from": 13000, "to": 23000},
  {"type": "none_of", "conditions": [{"type": "weather", "weather": ["rain", "thunder"]}]}
]
```

| Type | Fields | Holds when |
| --- | --- | --- |
| `biome` | `biomes`: ids or `#tags` | The spot is in one of the biomes |
| `dimension` | `dimensions`: ids | The spot is in one of the dimensions |
| `time` | `from`, `to`: day ticks 0-24000 | The time of day is in range; `from` above `to` wraps past midnight |
| `weather` | `weather`: `clear`, `rain`, `thunder` | The weather is one of these |
| `height` | `min`, `max` (both optional) | The spot's Y is in range |
| `any_of` | `conditions` | Any nested condition holds |
| `none_of` | `conditions` | No nested condition holds |

Bare type names mean the `wanderers_journal` namespace. Types from mods are written in full, such as `mymod:moon_phase` ([API: Sections](API-Sections.md#find-conditions)).

## Recording order

The spyglass records what it looks at within 64 blocks. The find must stay in view for the server's `finds.scanTime` (2) seconds.

See also: [Finds](Finds.md), [Data Files](Data-Files.md)
