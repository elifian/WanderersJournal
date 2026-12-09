# Journal Look

Resource pack files that change the journal itself: marker types, chapter hatches, tab shapes, typefaces, toast icons, line styles and the pen palette. Also the item tags for ink and compasses.

## Marker types

`assets/<ns>/wanderers_journal/markers/<name>.json`; the id is `<ns>:<name>`. The shipped `house.json`:

```json
{"icon": "wanderers_journal:textures/gui/markers/house.png", "name": "marker.wanderers_journal.type.house", "order": 1}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `icon` | texture | none | Icon on the map |
| `name` | lang key | required | Name in the picker |
| `order` | integer | required | Position in the picker |
| `kind` | `icon` or `text` | `icon` | `text` draws the label itself (the shipped Title type) |
| `picker` | boolean | `true` | `false` keeps the type out of the marker picker |

Built-in ids: `wanderers_journal:flag`, `house`, `cave`, `portal`, `grave` (Death), `skull`, `cross`, `question`, `title`, and `rumor` for rumour circles. An unknown type draws as a flag.

![The marker picker](../images/look/marker_types.png)

The picker lists types by `order`: 1 flag (0), 2 house (1), 3 cave (2), 4 portal (3), 5 grave (4), 6 skull (5). The arrows scroll on to cross, question and title.

## Chapter hatches

The bestiary and finds tell chapters apart by hatched patterns, files in `assets/<ns>/wanderers_journal/hatches/<name>.json`. The shipped `overworld.json` and `plants.json`:

```json
{"dimensions": ["minecraft:overworld"], "textures": ["wanderers_journal:textures/gui/journal/hatch/overworld/arrows.png"]}
```

```json
{"chapters": ["wanderers_journal:plants"], "textures": ["wanderers_journal:textures/gui/journal/hatch/plants/flowers.png"]}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `textures` | list of textures | required, non-empty | 32x16 hatch images |
| `dimensions` | list of ids | `[]` | Bestiary chapters (dimensions) that use them |
| `chapters` | list of ids | `[]` | Other chapters (finds kinds, `wanderers_journal:bestiary_other`) that use them |
| `wash_color` | `#RRGGBB` | taken from the texture | Colour of the wash under the hatch |
| `wash_alpha` | 0-1 | 0.3 | Strength of the wash |

The set `wanderers_journal:default` serves chapters no file names. Client `chapters.style` picks hatches, vivid hatches or plain colours; `chapters.hatches` forces a list of hatch textures for every chapter.

## Tab shapes

`assets/<ns>/wanderers_journal/tab_shapes/<path>.json`; the id is `<ns>:<path>`. Shipped: `wanderers_journal:round`, `notch` (marker tabs) and `straight`.

```json
{"texture": "mypack:textures/gui/journal/tabs/ribbon.png", "x": -10, "icon_lift": 1}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `texture` | texture | `<ns>:textures/gui/journal/tabs/<path>.png` | Tab art, drawn at twice the art size as a tab of the left edge |
| `x` | integer | -10 | Position of the sprite relative to the cover |
| `icon_lift` | integer | 1 | Art pixels the icon is raised |

The right edge mirrors the art, top and bottom turn it; the rightmost column stretches to the paper. Where the sprite is opaque the tab sits under the paper, and the opaque outline decides how far the tab sticks out.

## Typefaces

The `interface.font` button cycles typefaces: shipped `wanderers_journal:pixel`, `script` and `vanilla`, and any in `assets/<ns>/wanderers_journal/typefaces/<path>.json`:

```json
{"font": "mypack:journal_hand", "name": "font.mypack.journal_hand", "order": 100}
```

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `font` | font id | required | A vanilla font definition, here `assets/mypack/font/journal_hand.json`; `minecraft:uniform` works too |
| `name` | lang key or text | required | Shown on the button |
| `order` | integer | 100 | Sort order; the shipped ones take 0-2 |

A typeface whose font file is missing is skipped with a warning. Glyphs sit on the 9-unit line of the game font: ascent 7-8 and height up to 9 keep lines apart.

## Toast icons

`assets/wanderers_journal/wanderers_journal/notice_icons/<slot>.json`, only in the `wanderers_journal` namespace, either an item or a 16x16 sprite:

```json
{"item": "minecraft:ink_sac"}
```

```json
{"sprite": "wanderers_journal:textures/gui/journal/buttons/tools/pen.png"}
```

| Slot | Shipped icon |
| --- | --- |
| `journal` | journal |
| `ink` | ink sac |
| `markers` | markers tab |
| `lines` | pen |
| `scraps` | scissors |
| `map` | map tab |
| `rumor` | journal |
| `target` | compass |
| `discovery` (new bestiary and finds pages) | journal |
| `export` (a map picture in progress) | map export |

A slot without a file keeps the shipped icon.

## Line styles

Datapack files `data/<ns>/wanderers_journal/stroke_styles/<path>.json`:

```json
{"dash": 6, "gap": 2, "order": 10}
```

- `dash` and `gap` are lengths 0-64; `gap` 0 draws a solid line, `dash` 0 draws dots. `order` sorts the style key's cycle.
- Shipped: `wanderers_journal:solid` (0/0, order 0), `dashed` (4/3, order 1), `dotted` (0/2, order 2). A file with a shipped id replaces it.
- The name is the lang key `stroke.<ns>.style.<path>`, or the path. The server sends its styles to every player; a line whose style is gone draws solid.

![Line styles on the map](../images/look/line_styles.png)

1. `solid`. 2. `dashed`. 3. `dotted`. 4. `dashed` at a larger width.

## Pen palette

`assets/wanderers_journal/wanderers_journal/pen_palette.json`:

```json
{"default": "#2E2021", "colors": ["#F9FFFE", "#F9801D"]}
```

`default` is the colour a new pen starts with, `colors` are what `[` and `]` step through; both optional. The shipped palette is the journal ink and the 16 dye colours. Ink is spent by the nearest dye colour whatever the palette.

## Ink and compass items

Item tags, set by a datapack:

| Tag | Shipped | Effect |
| --- | --- | --- |
| `wanderers_journal:ink/<colour>` (16 dye colours) | `#c:dyes/<colour>` | Adds one dye's worth of that colour |
| `wanderers_journal:ink/prismatic` | Prismatic Ink | Adds `drawing.multiDyeMultiplier` dyes' worth of every colour |
| `wanderers_journal:journal_compasses` | `minecraft:compass` | Attaches to the journal |

See also: [Map Paper](Map-Paper.md), [API: Sections](API-Sections.md#tab-shapes)
