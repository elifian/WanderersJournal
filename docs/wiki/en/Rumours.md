# Rumours

A rumour is a dashed circle with a question mark, drawn on the map around a structure, biome or place the player heard of.

## What a rumour shows

The circle sits somewhere around the place, which lies inside it but not at its centre. It shows on the journal map and the minimap, with the rumour's name in the tooltip. Client setting `rumors.showCircle` off leaves only the question mark.

When the place behind a new rumour has been found, a toast shows the rumour's name. Until then nothing shows: the server looks for the place over the next ticks and drops the rumour if it finds none.

![A rumour on the map](../images/rumours/circle.png)

1. The circle; the place lies somewhere inside it.
2. The question mark of the rumour.
3. A paper note that shows near rumours, see [Map Paper](Map-Paper.md#notes).

## Where they come from

- completing an advancement;
- using an item;
- trading with a villager or a wandering trader;
- an operator's command or another mod.

The seven rumours that ship with the mod, in the built-in datapack `wanderers_journal:vanilla_rumors` (enabled by default):

| Rumour | About | Told by |
| --- | --- | --- |
| A village beyond the hills | a village, 256-3072 blocks away | trading with a wandering trader, 30% |
| A watchtower with crossbowmen | a pillager outpost, 384-4096 | trading with a cartographer, 20%; the Voluntary Exile advancement |
| Lights under the sea | an ocean monument, 512-6144 | trading with a cartographer, 20% |
| A dark house in the woods | a woodland mansion, 1024-10240 | trading with a cartographer, 10% |
| A silent city below | an ancient city, 256-10240 | the It Spreads advancement; using an echo shard, 50% |
| Black walls in the fire | a Nether fortress, 64-2048 | entering the Nether |
| An island of mushrooms | a mushroom fields biome, 512-10240 | trading with a wandering trader, 10% |

Modpacks add more, see [Rumours Data](Rumours-Data.md).

## When it goes

The circle disappears when:

- the owner's map explores the chunk of the true place;
- the owner comes within 48 blocks of it;
- the rumour expires, if its file sets an age in in-game days; the shipped ones last 20 days.

A player holds one copy of each rumour at a time, and at most `rumors.maxActive` (8) rumours, counting those still looked for. A trigger that found no place is ignored for five minutes.

```mermaid
flowchart TD
    T["Trigger: advancement, item, trade, command"] --> S["Server looks for the place over the next ticks"]
    S -->|"found"| N["Toast with the rumour's name, circle on the map"]
    S -->|"not found"| D["Rumour dropped, trigger ignored for five minutes"]
    N --> G1["Owner's map explores the true place"]
    N --> G2["Owner comes within 48 blocks"]
    N --> G3["Rumour expires, 20 days for the shipped ones"]
    G1 --> R["Circle removed"]
    G2 --> R
    G3 --> R
```

## Who sees it

A rumour is private by default. A team or public rumour is seen by the owner's team or everyone, like a [marker](Markers.md#who-sees-it).

Operators tell and remove rumours with `/journal rumors`, see [Commands](Commands.md#rumours).

See also: [Rumours Data](Rumours-Data.md), [Map](Map.md)
