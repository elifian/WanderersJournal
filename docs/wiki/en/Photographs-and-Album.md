# Photographs and Album

How Exposure photographs work with the bestiary and finds, and the album pages kept in the journal.

## Photographs

With [Exposure](https://www.curseforge.com/minecraft/mc-mods/exposure) installed (Minecraft 1.21.1), the journal becomes an album for the player's photographs, and bestiary pages open by a photograph instead of a kill.

- **Paste a photo into a page.** A photograph is dragged from the inventory onto a bestiary or finds page. It fits any creature or find that is in the frame.
- **Stacks.** Shift+click to stack several photographs into a pile. A pile is pasted in one go, each photo onto an empty page it fits.
- **Take it back.** Pulling a photograph by its corners takes it out of the journal.

When an operator closes a page with `/journal bestiary forget` or `/journal finds forget`, its photograph goes back to the player's inventory.

Other mods can teach the journal their own photograph items, see [API: Sections](API-Sections.md#photo-sources).

## Album

The Album tab holds pages of notes. Clicking a page starts writing on it.

| Limit | Server setting | Default |
| --- | --- | --- |
| Pages per album | `album.maxEntries` | 256 (1-512) |
| Characters per page | `album.maxText` | 512 (16-512) |

With Exposure, each page holds one photograph: it is dragged into the frame, and tearing the page out gives the photo back.

With the server's `map.knowledge` set to `journal`, the album is kept in the book: whoever holds the book reads and edits the same pages. With any other knowledge each player has their own album, even when the map is shared.

`/journal album forget <targets>` tears out every page of the players' albums and returns the photographs. Turning `modules.album` off hides the section and freezes the pages, but keeps them.

![An album page](../images/album/page.png)

1. The photograph in the page frame.
2. The note.
3. Tears the page out; the photograph goes back to the player.

See also: [Bestiary](Bestiary.md), [Finds](Finds.md), [Multiplayer](Multiplayer.md)
