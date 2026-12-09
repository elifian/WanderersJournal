# Bestiary

How creature pages open, what a page shows, and how to search and sort the contents.

## Opening a page

Defeating a creature once opens its page. With [Exposure](Photographs-and-Album.md) installed, pages open by a photograph pasted in instead of a kill.

Every living creature that can be summoned, is not a misc entity, and has a spawn egg or a natural spawn gets a page. Pack makers can hide pages or change what they say, see [Bestiary Data](Bestiary-Data.md).

Operators open and close pages with `/journal bestiary`, see [Commands](Commands.md#bestiary-and-finds).

## What a page shows

- health and attack damage;
- a danger rating from 0 to 5 skulls; a creature with as much health as a boss gets 5;
- where it lives: biomes and dimensions;
- what it drops;
- weaknesses (Smite, Bane of Arthropods, Impaling, healing potions that harm, water, freezing) and immunities (fire, freezing, fall, poison, deflected projectiles);
- a handwritten note for vanilla creatures, from the creeper to the zombified piglin.

A click on the Biomes line shades every explored chunk of the creature's biomes on the map. A click on the label above the map, or `B` on the map, hides the shading again.

The danger skulls, the health heart, the attack icon and dropped items can be drawn in journal ink instead of their own colours: client settings `bestiaryInk.danger`, `bestiaryInk.health`, `bestiaryInk.attack`, `bestiaryInk.drops` (all off).

![A bestiary spread](../images/bestiary/page.png)

1. Picture of the creature.
2. Name.
3. Danger, health and attack.
4. Description.
5. Biomes, realm and traits such as immunities. A click on the Biomes line shows the biomes on the map.
6. Drops.
7. A photograph pasted onto the page, see [Photographs and Album](Photographs-and-Album.md).

![Biomes of the horse on the map](../images/bestiary/habitat.png)

1. Whose biomes are shown; a click hides them.
2. Explored chunks of those biomes.

## Chapters

Pages are grouped into chapters, one per dimension and one for creatures with no dimension. A chapter bar marks them, by hatching (default), a brighter hatching, or plain colours: client setting `chapters.style` (`hatch`, `vivid_hatch`, `color`). The colours and hatch textures are `chapters.colors` and `chapters.hatches`; pack makers add hatches per dimension, see [Journal Look](Journal-Look.md#chapter-hatches).

## Search

| Syntax | Matches |
| --- | --- |
| `word` | name or drops containing the word |
| `@mod` | creatures from that mod |
| `#text` | creatures in an entity tag whose id contains the text |
| `$word` | description containing the word |
| `-word` | leaves out matches |
| `a \| b` | either |

## Sorting

The contents sort by name, newest or danger, and can hide creatures the player has not studied. The journal has buttons for both; the same choices are the client settings `bestiary.sort` (`name`) and `bestiary.hideUnknown` (off).

See also: [Finds](Finds.md), [Photographs and Album](Photographs-and-Album.md), [Bestiary Data](Bestiary-Data.md)
