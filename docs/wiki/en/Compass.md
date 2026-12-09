# Compass

Attaching a compass to the journal and what it adds.

## Attaching

The journal is crafted with a compass, shapeless. The journal comes out with the compass attached. Any item in the item tag `wanderers_journal:journal_compasses` works; the shipped tag holds `minecraft:compass` ([Journal Look](Journal-Look.md#ink-and-compass-items)).

## What it adds

- The compass appears on the journal screen and points north while the player looks at the map. In the Nether and the End its needle spins.
- The map shows the coordinates under the cursor.
- The markers section shows distances and sorts by them.

The compass covers controls on some pages, so by default it is left out of the bestiary, finds, album and other sections where it would be in the way: client setting `compass.hideOverSections`.

The server switches compasses off with `modules.compass`: no compass attaches any more and attached ones are hidden, but journals keep them.

See also: [Markers](Markers.md), [Map](Map.md)
