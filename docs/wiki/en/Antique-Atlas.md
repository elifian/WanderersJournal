# Antique Atlas

What happens to a world that used Antique Atlas once Wanderer's Journal replaces it. No setup is needed.

## Atlas items

Antique Atlas items (`antiqueatlas:antique_atlas` and `antiqueatlas:empty_antique_atlas`) load as Wanderer's Journals and keep the number of the atlas they were.

## Explored areas and markers

Once a second the server looks at every online player's inventory, offhand and ender chest for old atlases.

- The first player found carrying atlas N claims it. Its explored chunks are copied into that player's map over the following ticks, and its markers become that player's markers. Each atlas is copied once.
- Atlas markers take the server's `markers.defaultVisibility`, except that `private` becomes `team`.
- Old global markers become public server markers, and global tiles (`aAtlasTiles.dat`) become tile overrides. This runs once per world.
- Old tile ids are mapped to journal tiles by a table inside the mod, with biome fallbacks for the `_low`, `_valley`, `_mid`, `_high` and `_peak` variants. Chunks without a match are left out, and the log counts them.

The import is logged: `Antique Atlas N claimed by <player>: M markers`, then `Antique Atlas N imported: C chunks, U without a tile`.

## A lost atlas

If the atlas item is gone, an operator gives a journal bound to that atlas number:

```
/journal atlas give @p 3
```

The player who carries it claims atlas 3 as above, unless someone already did.

See also: [Commands](Commands.md#atlas), [Multiplayer](Multiplayer.md)
