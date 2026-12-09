# Drawing and Ink

Drawing lines on the journal map with the pen, loading ink into the journal, and prismatic ink.

## The pen

The pen button at the top of the map, or `X`, turns on drawing, and the line follows the mouse: roads, borders, rivers, warnings.

- While the pen is on, the right mouse button or Space moves the map. Esc puts the pen away.
- Holding Shift, or the straight line button, draws straight lines.
- Colour comes from the hue and lightness sliders, the picker square or a `#RRGGBB` code; `[` and `]` step through the dye colours.
- The width, the style (solid, dashed or dotted, plus any style a datapack adds) and who sees the line are picked too: private, team or public, as with [markers](Markers.md#who-sees-it).

![The pen panel](../images/drawing/pen_panel.png)

1. Hue.
2. Lighter or darker.
3. Colour as #RRGGBB.
4. Line width.
5. Line style.
6. Who sees the line.
7. Straight lines (or with Shift held).
8. Removes the last line.
9. Eraser.
10. Colour square.
11. Hue bar of the square.

## Fixing lines

- Clicking one of the player's own lines changes its look or deletes it; a right click deletes it at once.
- The undo button removes the last line drawn.
- The eraser removes the player's lines it is dragged over.
- Hovering someone else's line shows who drew it.

One player may keep `drawing.maxStrokesPerPlayer` (128) lines on the map. A line keeps at most `drawing.maxPointsPerStroke` (512) points after smoothing.

## Ink

Every block of line spends ink of the nearest dye colour; once that runs out, prismatic ink. What is left shows on the pen panel. In creative mode nothing is spent.

**Loading ink.** Right-clicking a stack of dyes onto the journal in the inventory loads the whole stack. Each dye adds 16 drops of its colour, which draw `drawing.blocksPerDye` (256) blocks of line. A bottle of Prismatic Ink adds ink of every colour, worth `drawing.multiDyeMultiplier` (8) dyes. The journal tooltip shows the drops left.

Placing and recolouring markers takes ink from the same supply, see [Markers](Markers.md#ink-cost).

With the server's `drawing.ink` set to `free`, drawing and markers cost nothing.

Which items count as which dye colour is set by item tags, see [Journal Look](Journal-Look.md#ink-and-compass-items).

## Prismatic Ink

Crafted from eight dyes of any colours and a glass bottle. Besides loading the journal, Prismatic Ink dyes things: used on a sheep, a tamed wolf or cat, or on wool, carpet, concrete, terracotta, glass or a candle, it changes the colour to a random other one. The server turns this off with `drawing.prismaticDyeing`.

## Keys

Rebind these in the client settings under Drawing Keys (`drawingKeys.*`). All but the pen key work only while the pen is on.

| Setting | Default | Action |
| --- | --- | --- |
| `drawingKeys.pen` | `x` | Pen on or off |
| `drawingKeys.eraser` | `v` | Eraser |
| `drawingKeys.straight` | `l` | Straight lines |
| `drawingKeys.undo` | `s` | Undo |
| `drawingKeys.width` | `w` | Next width |
| `drawingKeys.style` | `t` | Next style |
| `drawingKeys.visibility` | `f` | Next visibility |
| `drawingKeys.previousColour` | `[` | Previous dye colour |
| `drawingKeys.nextColour` | `]` | Next dye colour |

See also: [Map](Map.md), [Markers](Markers.md), [Journal Look](Journal-Look.md#line-styles)
