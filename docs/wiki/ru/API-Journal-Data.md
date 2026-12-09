# API: данные дневника

Как хранить свои значения для каждого владельца дневника: они сохраняются с миром, синхронизируются с клиентом и делятся так же, как карта.

Примеры написаны с именами Minecraft 1.21.1. На 26.x `ResourceLocation` называется `Identifier`, а `GuiGraphics` называется `GuiGraphicsExtractor`; в остальном API тот же.

## Регистрация

`JournalApi.registerJournalData(id, codec, streamCodec, empty)` возвращает `JournalData<T>`. Один и тот же id регистрируется с теми же кодеками на обеих сторонах при конструировании мода; на занятый id бросается исключение.

```java
public static final JournalData<List<String>> NOTES = JournalApi.registerJournalData(ResourceLocation.fromNamespaceAndPath("mymod", "notes"), Codec.STRING.listOf(), ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).cast(), List.of());
```

## Владельцы

Одно неизменяемое значение на владельца. Владелец зависит от `map.knowledge`: обычно это сам игрок, а при `journal` книга дневника у него в руках, так что все, кто держит эту книгу, делят значение. `JournalApi.journalOwner(player)` возвращает ключ владельца или `null`, пока книги нет.

## Сервер

В потоке сервера:

- `get(player)` возвращает значение владельца, пустое без владельца;
- `update(player, value -> ...)` заменяет его, сохраняет и отправляет всем игрокам этого владельца в сети.

```java
NOTES.update(player, notes -> Stream.concat(notes.stream(), Stream.of("found a well")).toList());
```

## Клиент

- `client()` хранит последнее присланное значение; пустое, пока оно не пришло, и без владельца;
- `revision()` растёт при каждом изменении, для кешей.

Значения пересылаются, когда меняется книга в руках или режим знания. Значения id, которые не регистрирует ни один установленный мод, остаются в сохранении нетронутыми. На этом построен альбом; метки и линии хранятся отдельно.

См. также: [API](API.md), [Мультиплеер](Multiplayer.md#чья-карта)
