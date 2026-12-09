# Map Scraps

Tearing a rectangle out of the journal map as an item, hanging scraps in item frames, and pasting them back.

## Tearing a scrap

With the scissors on the map panel (or `Z`) the player drags a rectangle over the map and confirms it. The area becomes a **Map Scrap**: a fixed snapshot of its tiles, lines and markers. Tearing costs nothing.

- A new rectangle replaces the selection.
- A click inside the selection or Enter tears the scrap.
- A right click or Esc drops the selection; a second Esc puts the scissors away.
- The selection snaps to chunks (client `scraps.snapToChunks`; off cuts along blocks) and never grows past the largest scrap the server allows.

| Server setting | Default | Effect |
| --- | --- | --- |
| `scraps.maxSize` | 1024 (16-4096) | Longest side of a scrap, in blocks |
| `scraps.requireJournal` | `true` | Tearing needs a journal in the inventory |
| `scraps.cooldown` | 1 (0-600) | Seconds between two scraps of one player |

![Selecting a scrap](../images/scraps/selection.png)

1. Scissors, active.
2. The selection.
3. Its size in blocks.

```mermaid
flowchart LR
    S["Scissors: drag a rectangle"] --> T["Click inside or Enter"]
    T --> I["Map Scrap item"]
    T -->|"scraps.afterTearing: mark"| H["Torn chunks leave the shared map"]
    H -->|"explored again"| B["Chunks back on the map"]
    I --> F["Item frame shows the picture"]
    I -->|"right click onto the journal"| P["Unexplored chunks join the map, scrap used up"]
```

## Torn areas

With the server's `scraps.afterTearing` at `none` (default), the journal map stays whole. With `mark`, the torn chunks leave the map of everyone who shares it and a ragged hole shows in their place. They come back, and can be torn again, only once explored again. A selection over such a hole turns red and cannot be confirmed.

A map remembers up to `scraps.maxTornChunks` (65536) torn chunks; past that the oldest tears heal at once.

## Scraps in item frames

A scrap in an item frame shows its picture like a filled map.

- **One scrap over several frames.** The same scrap put in neighbouring frames on one wall, all turned the same way, spreads over them like a poster: the largest rectangle of those frames is covered by one sheet of paper, ragged only at the edge of the whole sheet, with the map in the middle.
- **Several scraps as one map.** Scraps of one size in frames side by side on one wall, turned the same way, join into one map. Each frame shows its own part, each scrap is drawn where its area lies, gaps stay paper, and the ragged edge runs around the whole map.

Client settings for frames:

| Setting | Default | Effect |
| --- | --- | --- |
| `scraps.joinFrames` | `true` | Join scraps in neighbouring frames as above |
| `scraps.joinGap` | 1 (0-4) | Empty wall blocks allowed between two frames that still join |
| `scraps.frameSize` | 0.75 (0.25-1) | Share of the frame side the longest side of a scrap covers |
| `scraps.pictureSize` | 1024 (64-4096) | Pixels of the longest side of a framed picture |
| `scraps.pictureCache` | 32 (4-1024) | Pictures kept drawn at once; the rest redraw when they come into sight |

## Pasting a scrap back

Right-clicking a scrap onto the journal in the inventory adds the chunks it shows that the player has not explored to the map, and the scrap is used up. The server turns this off with `scraps.pasteBack`.

## Textures

The paper edge, the tear and the selection frame are PNGs in `assets/wanderers_journal/textures/gui/journal/scrap/` (`paper.png`, `torn.png`, `selection.png`); the scissors icon is `textures/gui/journal/buttons/tools/scissors.png`. A resource pack replaces them.

See also: [Map](Map.md), [Configuration](Configuration.md)
