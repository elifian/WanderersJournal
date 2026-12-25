# Тайлы биомов

Как сервер выбирает тайл для чанка: правила биомов с холмами и пиками, триггеры по блокам и части строений. Как тайл выглядит, решает ресурспак, см. [Текстуры тайлов](Tile-Textures.md); [расширение для Aseprite](Aseprite-Extension.md) показывает лист на карте прямо во время рисования.

## Порядок выбора

1. Побеждает тайл, закреплённый модом (`JournalApi.overrideTile`).
2. Иначе тайл местности: сработавший триггер тайла, а без него сканирование поверхности по правилам биомов.
3. Подходящее правило тайла строения заменяет тайл местности.
4. Поставщики тайлов из модов опрашиваются от высокого приоритета к низкому; побеждает первый, кто вернул тайл. Если до них ничего не подошло, им передаётся `wanderers_journal:unknown` как текущий тайл.

## Правила биомов

Файлы `data/<ns>/wanderers_journal/biome_tiles/*.json`, в каждом одно правило или список. Из встроенного `minecraft.json`:

```json
[
  {"biomes": ["minecraft:forest"], "tile": "wanderers_journal:forest", "hills": "wanderers_journal:forest_hills", "peaks": "wanderers_journal:mountains"},
  {"biomes": ["minecraft:windswept_hills"], "tile": "wanderers_journal:hills"}
]
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `biomes` | id или `#tag`, строка или список | обязательно | Биомы правила |
| `tile` | id тайла | обязательно | Тайл биома |
| `hills` | id тайла | `tile` | Тайл холмистых чанков |
| `peaks` | id тайла | `hills`, иначе `tile` | Тайл пиков |
| `priority` | целое | 0 | Вес против других подходящих правил |

Если биому подходят несколько правил, решает счёт `priority × 2` плюс 1 за точный id (0 за тег); при равенстве побеждает правило, загруженное позже. Встроенный `fallback.json` ловит модовые биомы по общим тегам с отрицательными приоритетами, так что любое точное правило его перебивает:

```json
{"biomes": ["#c:is_birch_forest"], "tile": "wanderers_journal:birch", "hills": "wanderers_journal:birch_hills", "peaks": "wanderers_journal:mountains", "priority": -36}
```

Кроме `minecraft.json` и `fallback.json`, встроенные правила покрывают Astral Dimension, Create: Abyss, Fights & Frights, Hybrid Aquatic, Nether Experience, Thaumaturge, The Beyond и The Sift.

## Сканирование поверхности

В Верхнем мире каждая из 256 колонок чанка голосует за тайл своего биома:

- биомы из `#minecraft:is_ocean`, `#minecraft:is_river` или `#wanderers_journal:water` голосуют с весом 4, `#minecraft:is_beach` и `#wanderers_journal:shore` с весом 3, суша с весом 1;
- колонка глубже 7 блоков ниже уровня моря голосует за `wanderers_journal:ravine` с весом 12, лава за `wanderers_journal:lava` с весом 6;
- вода на поверхности в береговом биоме голосует за `wanderers_journal:water`, в сухопутном за `wanderers_journal:ow_river`, а в болотных биомах (`#minecraft:has_structure/ruined_portal_swamp`) за `wanderers_journal:swamp_water`.

Побеждает тайл с наибольшим числом голосов. Если сухопутных колонок не меньше 64, средняя поверхность в 55 блоках над морем или перепад `map.peakRelief` (32) дают тайл `peaks` правила; 30 блоков или `map.hillRelief` (10) дают `hills`.

![Колонки прибрежного чанка голосуют, и тайл, который получает чанк](../images/tiles/biome_votes.png)

1. 60 колонок океана голосуют за `water` с весом 4: 240.
2. 46 колонок пляжа голосуют за `shore` с весом 3: 138.
3. 150 колонок равнин голосуют за `plains` с весом 1: 150.
4. У `water` больше всего голосов, чанк рисуется водой.

![Равнины переходят в холмы и пики](../images/tiles/biome_hills.png)

1. Встроенное правило `minecraft:plains` рисует ровные чанки своим `tile`, `plains`.
2. Холмистые чанки берут его `hills`, `hills`.
3. Чанки пиков берут его `peaks`, `mountains_naked`.

У Незера и Энда свои сканы: лава и лавовые берега в Незере, пустота и эндерняк в Энде.

## Триггеры тайлов

Файлы `data/<ns>/wanderers_journal/tile_triggers/*.json` рисуют тайл, когда на поверхности набирается достаточно подходящих блоков; сканирование поверхности тогда не выполняется. Встроенный пример:

```json
{"blocks": ["#consort:atlas_taint"], "except_biome_namespaces": ["thaumaturge"], "min": 8, "priority": 100, "tile": "wanderers_journal:thaumaturge_taint"}
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `blocks` | id или `#tag`, строка или список | обязательно | Какие блоки считаются |
| `min` | целое 1-256 | 16 | Сколько колонок с подходящим верхним блоком нужно (листва не считается) |
| `tile` | id тайла | обязательно | Тайл при срабатывании |
| `priority` | целое | 0 | Выше проверяется раньше; первый сработавший побеждает |
| `except_biome_namespaces` | список строк | `[]` | Колонки в биомах этих неймспейсов не считаются |

## Тайлы строений

Файлы `data/<ns>/wanderers_journal/structure_tiles/*.json` рисуют части строений. Из встроенного `nether_fortress.json`:

```json
[
  {"pieces": ["minecraft:nemt"], "tile": "wanderers_journal:nether_throne", "priority": 160},
  {"pieces": ["minecraft:nebs"], "tile_x": "wanderers_journal:nether_bridge_x", "tile_z": "wanderers_journal:nether_bridge_z", "span": true, "priority": 100}
]
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `pieces` | список id | `[]` | Типы частей строения или id шаблонов jigsaw вроде `minecraft:village/plains/streets/corner_01` |
| `piece_words` | список строк | `[]` | Слова имени файла шаблона jigsaw и его папки, разделённые `/`, `_` и `-`: `["church", "temple"]` подходит к `mymod:village/houses/old_temple_2` |
| `structures` | список id или `#тегов` | `[]` (любые) | Строения, которым принадлежит часть |
| `tile` | id тайла | | Тайл части |
| `tile_x`, `tile_z` | id тайлов | | Тайлы для частей вдоль X или Z; оба или ни одного |
| `span` | логическое | `false` | Часть длиннее 16 блоков закрывает все чанки вдоль своей оси; иначе только чанк в центре |
| `priority` | целое | 0 | Побеждает самое высокое подходящее правило |

Правилу нужны `pieces`, `piece_words` или `structures` и `tile` либо оба `tile_x` и `tile_z`. Встроенные правила деревень и крепостей используют приоритеты от 80 до 160. Деревни других модов, которые добавляют свои строения в `#minecraft:village` (Luki's Grand Capitals, ChoiceTheorem's Overhauled Village, Towns and Towers), получают тайлы из встроенных правил `piece_words` с приоритетами от 20 до 60, поэтому точное правило `pieces` выше 60 их перекрывает.

![Мост адской крепости пересекает лаву](../images/tiles/biome_structures.png)

1. Прямой пролёт моста (`minecraft:nebs`) вдоль X: `span` кладёт `nether_bridge_x` на каждый чанк вдоль его оси.
2. Тот же пролёт вдоль Z берёт `nether_bridge_z`.
3. Перекрёсток (`minecraft:nebcr`, приоритет 120) перебивает пролёты и рисует `nether_bridge`. Лава сшита со всеми тайлами моста, поэтому остаётся цельной, а мосты рисуют к ней свои края.

См. также: [Текстуры тайлов](Tile-Textures.md), [API: тайлы карты](API-Map-Tiles.md), [Файлы данных](Data-Files.md), [Расширение для Aseprite](Aseprite-Extension.md)
