# Commands

All commands live under `/journal` and need operator permission (level 2). Targets use the usual selectors (`@p`, `@a`, names).

## Markers

| Command | Effect |
| --- | --- |
| `/journal marker add <type> <x z> world [tag] [label]` | Place a public server marker |
| `/journal marker add <type> <x z> <owners> private\|team\|public [tag] [label]` | Place one marker for each listed player |
| `/journal marker remove <uuid>` | Remove one marker |
| `/journal marker clear <tag>` | Remove every marker with this tag, of every owner |
| `/journal marker clear <tag> world` | Remove server markers with this tag |
| `/journal marker clear <tag> <players>` | Remove these players' markers with this tag |

`<type>` is a marker type id such as `wanderers_journal:house` ([Markers](Markers.md#types)). The tag holds up to 32 characters. When the same owner already has a marker with this tag within 8 blocks, no new one is placed.

```
/journal marker add wanderers_journal:house 120 -340 world town "Town hall"
/journal marker clear town world
```

## Map

`/journal map reveal <radius>` explores every chunk within `radius` (1-128) chunks of the player running it, into the map they draw into. It fails in an ignored dimension, without a journal under `journal` knowledge, and before the map is ready.

```
/journal map reveal 16
```

## Atlas

`/journal atlas give <targets> <id>` gives each target a new journal bound to the Antique Atlas with that number. A full inventory drops it. See [Antique Atlas](Antique-Atlas.md).

```
/journal atlas give Steve 3
```

## Bestiary and finds

The two catalogs share one syntax; only `bestiary` becomes `finds`.

| Command | Effect |
| --- | --- |
| `/journal bestiary discover <targets> all` | Open every page |
| `/journal bestiary discover <targets> chapter <chapter>` | Open every page of a chapter |
| `/journal bestiary discover <targets> <id>` | Open one page |
| `/journal bestiary forget <targets> all\|chapter <chapter>\|<id>` | Close pages; pasted photographs go back to the inventory |
| `/journal bestiary list <target> [found\|missing]` | List pages, open (default) or not |
| `/journal bestiary count <target>` | Count a player's open pages |

Bestiary chapters are dimension ids plus `wanderers_journal:bestiary_other`. Finds chapters are kinds, such as `wanderers_journal:plants`.

```
/journal bestiary discover @a minecraft:creeper
/journal finds list @p missing
```

## Album

`/journal album forget <targets>` tears out every album page of the targets and returns the photographs.

## Rumours

| Command | Effect |
| --- | --- |
| `/journal rumors tell <targets> <rumor>` | Tell a rumour; its place is looked for over the next ticks |
| `/journal rumors forget <targets> all\|<rumor>` | Remove rumours |
| `/journal rumors list <target>` | List a player's rumours with their places |

```
/journal rumors tell @p wanderers_journal:village
```

When no rumour files are loaded, the command says so: the built-in pack is enabled with `/datapack enable "wanderers_journal:vanilla_rumors"`, or files are added with a datapack.

See also: [Configuration](Configuration.md), [Markers](Markers.md)
