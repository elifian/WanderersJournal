# Markers

Marker types, who sees a marker, colours and their ink cost, graves, the markers section, pins, the Locator Bar and being led to a marker.

## Placing a marker

- `N` opens a new marker where the player stands.
- A double click on the journal map opens one at that spot.
- Clicking a marker on the map opens its window: name, type, colour, visibility, description, delete.

A label holds up to 48 characters, a description up to 256 and several lines. The description shows on the marker page and, shortened, in the map tooltip. The tooltip over someone else's marker names its author, or says it is a server marker.

One player may place `markers.maxPerPlayer` (256) markers by hand.

![The marker editor](../images/markers/editor.png)

1. Name.
2. Type; the arrows scroll through the rest.
3. Back to the type's own colours.
4. Hue and lightness.
5. Swaps the sliders for a colour square and a hex field.
6. Description.
7. Who sees the marker.
8. Pin to tab, see [Pins](#pins).
9. Lead me there, see [below](#lead-me-there).
10. Delete.
11. Cancel.
12. Save.

## Types

| Type | Id |
| --- | --- |
| Flag | `wanderers_journal:flag` |
| House | `wanderers_journal:house` |
| Cave | `wanderers_journal:cave` |
| Portal | `wanderers_journal:portal` |
| Death | `wanderers_journal:grave` |
| Skull | `wanderers_journal:skull` |
| Cross | `wanderers_journal:cross` |
| Question | `wanderers_journal:question` |
| Title | `wanderers_journal:title` |

**Title** markers have no icon: they write their name on the map. A title has three sizes that grow with the zoom, turns in 15° steps (mouse wheel or drag in the marker window) and can space its letters out. Titles suit seas, ridges and kingdoms. Titles are left off the minimap and the Locator Bar.

The ids are what `/journal marker add` takes. Resource packs add more types, see [Journal Look](Journal-Look.md#marker-types).

## Who sees it

Each marker is **private** (only its owner), **team** (the owner's scoreboard team) or **public** (everyone). New markers start with the server's `markers.defaultVisibility` (`private`).

## Colour

A marker keeps its type's colours, or takes any colour from the hue and lightness sliders, the picker square, or a `#RRGGBB` field. The map, the minimap, the markers section and the Locator Bar draw it in that colour.

## Ink cost

With the server's `drawing.ink` at `dye` (default), markers cost ink like lines do:

| Action | Ink, in blocks of line |
| --- | --- |
| Place a marker by hand | `markers.inkToCreate` (16) |
| Give it a new colour | `markers.inkToRecolor` (8) |
| Return to the type's colours | free |

A coloured marker uses the nearest dye colour, falling back to prismatic ink; a marker without a colour uses black. The marker window shows the price and the ink left. Graves, block markers and server markers are free. In creative mode ink is not spent. See [Drawing and Ink](Drawing-and-Ink.md#ink) for loading ink.

## Graves

When the player dies, a Death marker appears at the spot. The server keeps `markers.maxGraves` (8) per player and removes the oldest past that. Graves are switched off with `modules.graves`.

## The markers section

Lists every marker the player can see, with search, sorting by name or newest, and a dimension filter; any marker can be shown on the map from here. With a [compass](Compass.md) attached to the journal the list also shows distances and sorts by them.

![The markers section](../images/markers/section.png)

1. Search.
2. Sort order.
3. This dimension or all of them.
4. A marker: icon, name, type and distance.
5. Pin to tab.
6. Type, dimension, owner, who sees it, coordinates.
7. Pin to tab, for the marker on the right page.
8. Lead me there.
9. Show on the map.
10. Edit.

## Pins

Pin up to 7 markers to tabs on the journal edge to open them with one click.

## Hiding markers

`H` in the journal hides and shows markers on the map. Client setting `markers.alwaysShowNames` writes every marker's name on the journal map instead of only on hover.

## Locator Bar

Markers in the player's dimension within `locatorBar.range` (1000) blocks show on the Locator Bar, in their colour. On 1.21.1 this needs the Locator Bar mod; on 26.x the vanilla bar shows them. `locatorBar.markers` turns it off.

## Lead me there

The target button on a marker page or in the marker window, or a middle click on a marker on the journal map, makes that marker the one place the player is led to. Pressing again stops it.

- While the marker is beyond the minimap, an arrow at its edge points the way; once it is on the minimap, the arrow stands over it.
- The distance is written next to the arrow (`target.showDistance`).
- A target in another dimension waits until the player goes there.
- The target is remembered per world or server, and is cleared when the marker is deleted or the player comes within `target.arriveDistance` (8) blocks.

See also: [Map](Map.md), [Block Markers](Block-Markers.md), [Commands](Commands.md#markers)
