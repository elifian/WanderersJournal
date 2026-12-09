# FAQ

**What do I need?**
Wanderer's Journal. On Fabric, also Fabric API. Exposure and Locator Bar are optional.

**Which versions?**
Minecraft 1.21.1, 26.1.2, 26.2 and 26.3 on NeoForge and Fabric, and 26.4 on Fabric.

**Client or server?**
Both. The server explores the map and stores markers and pages; the client draws the journal. A client alone still keeps a map, markers and lines, see [Client-Only](Client-Only.md).

**Which teams does it use?**
Vanilla scoreboard teams. Other team mods can plug in through the API.

**Can everyone share one map?**
Yes, with `map.knowledge` set to `server`.

**Can the map belong to the book instead of the player?**
Yes, with `map.knowledge` set to `journal`. Whoever holds the book reads and fills its map and album.

**Why is there no Finds tab?**
Finds are off by default; `modules.finds` on the server turns them on.

**Why is there no picture export button?**
It is off by default; client `modules.export` turns it on.

**How do I turn off the shipped rumours?**
`/datapack disable "wanderers_journal:vanilla_rumors"`.

**What happens to my Antique Atlas world?**
Atlases become journals and their maps and markers move over, see [Antique Atlas](Antique-Atlas.md).

**Can I use it in a modpack?**
The license is CC BY-NC-SA 4.0.
