# Finds

Plants, structures, creatures and places that get a journal page once the player studies them through a spyglass.

## Turning finds on

Finds are off by default. The server turns them on with `modules.finds` in `server.json5` or the Server tab of the settings screen. The Finds tab then shows on the right edge of the journal.

## Recording a find

To record one, the player looks through a spyglass at something the journal does not have yet and holds it in view for `finds.scanTime` (2) seconds. The spyglass reaches 64 blocks. It checks, in this order:

1. blocks the view passes over;
2. creatures in the view;
3. structures and places where the view stops.

While a find is being recorded, the spyglass zooms in a little (client `finds.spyglassFocus`) and writes the find's name on a note (client `finds.spyglassName`). Both are on by default.

A photograph pasted onto a find page also records it, see [Photographs and Album](Photographs-and-Album.md).

## What ships

The mod has two finds as examples: the **rose bush** in the Plants chapter and the **village** in the Structures chapter. Modpacks add the rest with datapacks, see [Finds Data](Finds-Data.md).

## The section

Finds are grouped into chapters by kind, with the same chapter bar as the [bestiary](Bestiary.md#chapters). Search uses the bestiary syntax. The contents sort by name or newest and can hide what has not been found: client settings `finds.sort` (`name`) and `finds.hideUnknown` (off), also switched from the journal.

Operators record and remove finds with `/journal finds`, see [Commands](Commands.md#bestiary-and-finds).

See also: [Bestiary](Bestiary.md), [Finds Data](Finds-Data.md)
