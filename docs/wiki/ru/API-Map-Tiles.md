# API: тайлы карты

Чтение и изменение тайлов карты из кода: поставщики тайлов, закреплённые тайлы, исследованные чанки, оттенки, оверлеи, текстуры тайлов, клиентская карта и зацикленный мир.

Примеры написаны с именами Minecraft 1.21.1. На 26.x `ResourceLocation` называется `Identifier`, а `GuiGraphics` называется `GuiGraphicsExtractor`; в остальном API тот же.

## Сервер

Всё это вызывается в потоке сервера.

| Метод | Действие |
| --- | --- |
| `tile(level, chunk)` | Сохранённый тайл чанка или `null` |
| `rescan(level, chunk)` | Просканировать чанк заново |
| `explored(player, dimension, chunk)` | Знает ли карта игрока этот чанк |
| `explore(player, level, chunk)` | Добавить один чанк на карту игрока |
| `reveal(player, radius, finished)` | Добавить все чанки в радиусе `radius`; новый вызов отменяет текущий; `false`, если у игрока нет карты |
| `registerTileListener(listener)` | Слушать каждое изменение сохранённого тайла со старым и новым id |
| `overrideTile(level, chunk, tile)` | Закрепить тайл; `null` снимает закрепление и сканирует заново |
| `tileOverride(level, chunk)` | Закреплённый тайл или `null` |

Закреплённый тайл сохраняется с миром, побеждает правила данных и поставщиков тайлов и виден сразу. Поставщик удобен для тайлов, которые зависят от состояния мира, а закрепление для тайлов, расставленных вручную.

## Поставщики тайлов

`TileProvider` видит чанк и выбранный до него тайл (`wanderers_journal:unknown`, если ничего не подошло) и возвращает замену или `null`. Поставщики с высоким приоритетом вызываются раньше, побеждает первый ответ не `null`, а регистрация с тем же id заменяет прежнюю.

```java
JournalApi.registerTileProvider(ResourceLocation.fromNamespaceAndPath("mymod", "corruption"), 100, (level, chunk, current) -> Corruption.isCorrupted(level, chunk.getPos()) ? ResourceLocation.fromNamespaceAndPath("mymod", "corrupted") : null);
```

Тайлу нужны текстуры: файл пака или `registerTileTextures`.

## Текстуры тайлов из кода

`registerTileTextures(tile, spec)` объявляет набор тайла с полями JSON-файла ([Текстуры тайлов](Tile-Textures.md)). Вызывается он в client setup; набор применяется при каждой перезагрузке ресурсов, а файл пака для того же тайла его заменяет.

```java
JournalApi.registerTileTextures(ResourceLocation.fromNamespaceAndPath("mymod", "corrupted"), new TileTextureSpec(
        List.of(new TileTextureSpec.Texture(ResourceLocation.fromNamespaceAndPath("mymod", "textures/tiles/corrupted.png"), 1)),
        List.of(), Map.of(), Optional.empty(), List.of()));
```

`TileTextureSpec(textures, groups, stitch, shoreWater, flowsInto)` бросает исключение, если `textures` пуст или вес не положительный. В `TileRef` лежит id тайла или запись `#группа`.

## Оттенки

`TileTint` возвращает ARGB-множитель на чанк; он применяется на карте, миникарте, обрывках и экспорте, несколько оттенков перемножаются. Нарисованная картинка кешируется, так что `stamp()` должен возвращать новое значение всякий раз, когда ответы поменялись бы.

```java
JournalApi.registerTileTint(new TileTint() {
    @Override
    public int tint(ResourceKey<Level> dimension, int chunkX, int chunkZ, ResourceLocation tile) {
        return Seasons.isWinter() ? 0xFFD8E4FF : 0xFFFFFFFF;
    }

    @Override
    public long stamp() {
        return Seasons.revision();
    }
});
```

## Оверлеи

`MapOverlay` рисует на карте. `render` рисует поверх всего; `renderGround` рисует прямо над тайлами, под потёртостями бумаги, заметками, подсветкой и метками, для заливки территорий или сеток. `tooltip` и `mouseClicked` работают только на карте дневника. `clearings` не пускает украшения бумаги на рисунок оверлея: `around` расчищает круг, `rect` прямоугольник, повёрнутый на градусы, `cutout` силуэт значка.

`MapProjection` переводит между миром и экраном (`screenX`, `screenY`, `worldX`, `worldZ`), даёт область и `scale()`, а `kind()` говорит, где идёт отрисовка:

| `MapKind` | Где |
| --- | --- |
| `JOURNAL` | Карта дневника, единственная с курсором и кликами |
| `MINIMAP` | Миникарта |
| `SCRAP` | Картинка обрывка, кешируется |
| `EXPORT` | Сохраняемый PNG |

`compact()` истинно для миникарты и обрывков. Зарегистрированные оверлеи рисуются и на обрывках, и в экспорте.

## Клиентская карта

`JournalApi.clientMap()` читает то, что показывает дневник игрока, для миникарт и веб-карт других модов:

| Метод | Возвращает |
| --- | --- |
| `tile(dimension, chunkX, chunkZ)` | Тайл чанка или `null` |
| `known(dimension, chunkX, chunkZ)` | Знает ли его карта игрока |
| `heard(dimension, chunkX, chunkZ)` | Известен ли он только с чужих слов |
| `revision()` | Счётчик, растущий при каждом изменении |

## Зацикленный мир

Мод, чьи измерения повторяются, регистрирует `WorldWrap`; `period(dimension)` возвращает `WorldWrap.Period(minX, minZ, size)` или `null`. Размеры кратны 16. Побеждает последняя регистрация.

См. также: [Тайлы биомов](Biome-Tiles.md), [Текстуры тайлов](Tile-Textures.md), [API](API.md)
