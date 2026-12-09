# API: Journal Data

Storing a mod's own values per journal owner: saved with the world, synced to the client, and shared the same way the map is.

Examples use Minecraft 1.21.1 names. On 26.x, `ResourceLocation` is `Identifier` and `GuiGraphics` is `GuiGraphicsExtractor`; the API is otherwise the same.

## Registering

`JournalApi.registerJournalData(id, codec, streamCodec, empty)` returns a `JournalData<T>`. The same id is registered with the same codecs on both sides during mod construction; a taken id throws.

```java
public static final JournalData<List<String>> NOTES = JournalApi.registerJournalData(ResourceLocation.fromNamespaceAndPath("mymod", "notes"), Codec.STRING.listOf(), ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).cast(), List.of());
```

## Owners

One immutable value per owner. The owner follows `map.knowledge`: the player, or with `journal` the journal book the player holds, so everyone holding that book shares the value. `JournalApi.journalOwner(player)` returns the owner key, or `null` while no book is held.

## Server side

On the server thread:

- `get(player)` returns the owner's value, empty without an owner;
- `update(player, value -> ...)` replaces it, saves it and sends it to every online player of that owner.

```java
NOTES.update(player, notes -> Stream.concat(notes.stream(), Stream.of("found a well")).toList());
```

## Client side

- `client()` holds the value last sent; empty before it arrives and without an owner;
- `revision()` grows on every change, for caching.

Values are resent when the held book or the knowledge mode changes. Values of ids no installed mod registers stay in the save untouched. The album is built on this; markers and lines are stored separately.

See also: [API](API.md), [Multiplayer](Multiplayer.md#who-owns-the-map)
