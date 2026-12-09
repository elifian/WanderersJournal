# Bestiary Data

Bestiary files hide creatures or change what their pages say.

## Which creatures get a page

Without a file, a page is generated from the game's own data: habitat, drops, health, attack and danger; a creature with 200 health or more gets danger 5.

## Files

`data/<ns>/wanderers_journal/bestiary/<path>.json`. By default the file id `<ns>:<path>` is the creature it describes, so `data/minecraft/wanderers_journal/bestiary/allay.json` is the allay's file. The mod ships 29 such files. The shipped `allay.json`:

```json
{"habitat": {"biomes": ["#minecraft:has_structure/pillager_outpost", "#minecraft:has_structure/woodland_mansion"]}}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `entity` | entity id | the file id | Creature this file describes |
| `hidden` | boolean | `false` | Removes the page |
| `replace` | boolean | `false` | Lists below replace the generated ones instead of adding to them |
| `description` | lang key or text | generated | Page text |
| `habitat.biomes` | ids or `#tags` | generated | Biomes; dimensions are worked out from them unless given |
| `habitat.dimensions` | ids | generated | Dimensions |
| `drops` | item ids | generated | Drops |
| `danger` | integer 0-5 | computed | Danger rating |
| `category` | id | none | Passed to `BestiaryEntry.category` for mods |

Hide a creature:

```json
{"entity": "minecraft:giant", "hidden": true}
```

A file naming an unknown or non-living entity is skipped with a warning.

The `$` search of the bestiary looks in the description.

See also: [Bestiary](Bestiary.md), [API: Sections](API-Sections.md#bestiary-fields)
