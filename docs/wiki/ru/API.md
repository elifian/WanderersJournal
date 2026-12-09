# API

Другие моды работают с дневником через `dev.elifian.journal.common.api.JournalApi`. Здесь описаны команды, общий доступ к картам, метки, метки блоков, слухи, бестиарий и находки; у тайлов карты, данных дневника и разделов дневника свои страницы.

Примеры написаны с именами Minecraft 1.21.1. На 26.x `ResourceLocation` называется `Identifier`, а `GuiGraphics` называется `GuiGraphicsExtractor`; в остальном API тот же.

Всё регистрируется при конструировании мода или в common setup, если у метода не сказано иначе. Методы, которые читают или меняют мир, вызываются в потоке сервера.

## Обзор

| Область | Методы | Страница |
| --- | --- | --- |
| Тайлы карты | `registerTileProvider`, `rescan`, `tile`, `explored`, `explore`, `reveal`, `registerTileListener`, `overrideTile`, `tileOverride`, `registerTileTint`, `registerTileTextures`, `registerOverlay`, `clientMap`, `registerWorldWrap` | [API: тайлы карты](API-Map-Tiles.md) |
| Сохранённые данные | `registerJournalData`, `journalOwner` | [API: данные дневника](API-Journal-Data.md) |
| Интерфейс дневника | `registerSection`, `registerTabShape`, `registerBestiaryField`, `registerPhotoSource`, `registerFindCondition`, `registerRumorTrigger` | [API: разделы](API-Sections.md) |
| Команды и общий доступ | `registerTeamProvider`, `registerMapSharing` | ниже |
| Метки | `addMarker`, `removeMarker`, `markers`, `registerBlockMarker`, `markBlock`, `unmarkBlock`, `blockMarker` | ниже |
| Каталоги | `bestiaryEntry`, `discover`, `discovered`, `forget`, `finds`, `discoverFind`, `foundFinds`, `forgetFind` | ниже |
| Слухи | `tellRumor`, `forgetRumor`, `rumors`, `fireRumorTrigger` | ниже |

```mermaid
flowchart TD
    A["Конструктор мода, обе стороны: registerJournalData"] --> B["Конструктор или common setup: команды, общий доступ к картам, источники тайлов, метки блоков, источники фото, условия находок, триггеры слухов"]
    B --> C["Client setup, только клиент: разделы, формы вкладок, поля бестиария, оверлеи, оттенки и текстуры тайлов"]
    C --> D["Загрузка датапаков: файлы находок и слухов используют зарегистрированные условия и триггеры"]
    D --> E["Мир запущен, серверный поток: addMarker, markBlock, tellRumor, discover, explore"]
```

## Команды

`TeamProvider` возвращает название команды игрока или `null`, если команды нет. Из коробки дневник берёт ванильные команды табло.

```java
JournalApi.registerTeamProvider((server, player) -> Parties.partyName(server, player));
```

## Общий доступ к картам

Когда `modules.hearsay` включён, а `sharing.scope` стоит на `team`, игрок слышит карты, которые разрешает правило `MapSharing`. Без зарегистрированных правил действует `MapSharing.TEAMMATES`. Зарегистрированное правило его заменяет; если правил несколько, делится любое, вернувшее `true`.

```java
JournalApi.registerMapSharing((server, from, to) -> MapSharing.TEAMMATES.shares(server, from, to) || Alliances.allied(server, from, to.getUUID()));
```

`from` может быть не в сети: в кандидатах все игроки, которые когда-либо заходили. Правило вызывается в потоке сервера для каждого кандидата раз в `sharing.refresh` для каждого игрока, так что оно должно быть дешёвым. Когда источник перестаёт делиться, его чанки уходят из карты с чужих слов при следующем обновлении. Карта с чужих слов не меняет того, что считается исследованным.

## Метки

```java
UUID id = JournalApi.addMarker(level, player.getUUID(), MarkerTypeIds.HOUSE, "Camp", "mymod:camp", x, z, Visibility.TEAM);
JournalApi.removeMarker(server, id);
Collection<Marker> all = JournalApi.markers(server);
```

`addMarker` возвращает `null`, если у того же владельца уже есть метка с этим тегом ближе 8 блоков. `Marker` представляет собой record с `id`, `type`, `label`, `dimension`, `x`, `z`, `owner`, `visibility`, `tag` и остальным состоянием метки. `MarkerTypeIds` (`dev.elifian.journal.common.marker`) хранит встроенные id типов, `Visibility` (тот же пакет) принимает значения `PRIVATE`, `TEAM` или `PUBLIC`.

## Метки блоков

Правила из кода работают вместе с [правилами датапаков](Block-Markers.md). Сначала спрашиваются правила данных, затем правила из кода в порядке регистрации; побеждает первый ответ. `markBlock`, `unmarkBlock` и `blockMarker` работают только в потоке сервера, и всё это требует `modules.blockMarkers`.

```java
JournalApi.registerBlockMarker(ResourceLocation.fromNamespaceAndPath("mymod", "beacons"), BlockFilter.of(Blocks.BEACON), (level, pos, state, placer) -> new BlockMarkerSpec(MarkerTypeIds.FLAG, "Beacon", null, true));
UUID marker = JournalApi.markBlock(level, pos, MarkerTypeIds.HOUSE, "Town hall", Visibility.PUBLIC);
JournalApi.unmarkBlock(level, pos);
```

- `BlockFilter` задаёт дешёвую проверку, через которую проходит каждое изменение блока, так что её стоит делать поуже. Его строят `BlockFilter.of(Block...)` и `BlockFilter.of(TagKey<Block>)`.
- `BlockMarkerSpec(type, label, visibility, ownedByPlacer)`: при `visibility` = `null` берётся значение по умолчанию; `ownedByPlacer` отдаёт метку игроку, который поставил блок, если такой есть.
- `markBlock` отмечает уже стоящий блок, например из собственного скана строения; метка пропадает, когда блок заменяют. `blockMarker(level, pos)` возвращает id метки на позиции.
- Название, которое начинается с `§` и ключа перевода, показывается на языке каждого игрока. Игроки `§` набрать не могут.

## Бестиарий и находки

| Метод | Возвращает |
| --- | --- |
| `bestiaryEntry(EntityType<?>)` | Данные страницы или `null` для существа без страницы |
| `discover(player, type)`, `forget(player, type)` | `true`, если страница изменилась |
| `discovered(player)` | Id открытых страниц игрока |
| `finds()` | Id всех загруженных находок |
| `discoverFind(player, id)`, `forgetFind(player, id)` | `true`, если страница изменилась |
| `foundFinds(player)` | Id найденных игроком находок |

## Слухи

В потоке сервера:

- `tellRumor(player, id)` возвращает `false`, если слухи выключены, id неизвестен, слух у игрока уже есть или он упёрся в `rumors.maxActive`.
- `forgetRumor(player, id)` убирает один слух.
- `rumors(player)` перечисляет слухи игрока записями `Rumor` с настоящими местами.
- `fireRumorTrigger(player, predicate)` запускает собственный тип триггера мода, см. [API: разделы](API-Sections.md#триггеры-слухов).

См. также: [API: тайлы карты](API-Map-Tiles.md), [API: данные дневника](API-Journal-Data.md), [API: разделы](API-Sections.md)
