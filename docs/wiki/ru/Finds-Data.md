# Данные находок

Файлы находок добавляют страницы в раздел «Находки»: растения, строения, существа или места, записанные через подзорную трубу.

## Файлы

`data/<ns>/wanderers_journal/finds/<path>.json`; id находки `<ns>:<path>`. Встроенный `rose_bush.json`:

```json
{
  "kind": "wanderers_journal:plants",
  "blocks": ["minecraft:rose_bush"],
  "description": "find.minecraft.rose_bush.description",
  "picture": [
    {"pos": [0, 0, 0], "state": {"Name": "minecraft:grass_block", "Properties": {"snowy": "false"}}},
    {"pos": [0, 1, 0], "state": {"Name": "minecraft:rose_bush", "Properties": {"half": "lower"}}},
    {"pos": [0, 2, 0], "state": {"Name": "minecraft:rose_bush", "Properties": {"half": "upper"}}}
  ]
}
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `kind` | id | обязательно | Глава; её название в ключе `journal.wanderers_journal.finds.kind.<ns>.<path>` |
| `name` | ключ перевода | собранное | Название страницы |
| `description` | ключ перевода | нет | Текст страницы |
| `blocks` | id или `#tag` | `[]` | Блоки, которые считаются находкой |
| `structures` | id строений | `[]` | Строения |
| `entities` | id или `#tag` | `[]` | Существа |
| `conditions` | список | `[]` | Условия, которые должны выполняться все |
| `picture` | список блоков или id шаблона строения | `[]` | Картинка страницы |

Находке нужен хотя бы один из `blocks`, `structures`, `entities` или `conditions`. Находка только с `conditions` называется **местом**: она срабатывает там, где останавливается взгляд трубы и выполняются условия.

Встроенные виды: `wanderers_journal:plants` и `wanderers_journal:structures`.

## Картинки

- Список `{"pos": [x, y, z], "state": {"Name": ..., "Properties": {...}}}` ставит блоки.
- Строка задаёт id шаблона строения, например `minecraft:village/plains/houses/plains_small_house_1`. Рисуется до 4096 блоков; воздух, пустоты строений и блоки-шарниры не рисуются.

Встроенный `village.json`:

```json
{
  "kind": "wanderers_journal:structures",
  "name": "find.minecraft.village",
  "structures": ["minecraft:village_plains", "minecraft:village_desert", "minecraft:village_savanna", "minecraft:village_snowy", "minecraft:village_taiga"],
  "picture": "minecraft:village/plains/houses/plains_small_house_1"
}
```

## Условия

```json
"conditions": [
  {"type": "biome", "biomes": ["#minecraft:is_forest"]},
  {"type": "time", "from": 13000, "to": 23000},
  {"type": "none_of", "conditions": [{"type": "weather", "weather": ["rain", "thunder"]}]}
]
```

| Тип | Поля | Выполняется, когда |
| --- | --- | --- |
| `biome` | `biomes`: id или `#tag` | Место в одном из биомов |
| `dimension` | `dimensions`: id | Место в одном из измерений |
| `time` | `from`, `to`: тики дня 0-24000 | Время суток в диапазоне; если `from` больше `to`, диапазон переходит через полночь |
| `weather` | `weather`: `clear`, `rain`, `thunder` | Погода одна из этих |
| `height` | `min`, `max` (оба необязательны) | Y места в диапазоне |
| `any_of` | `conditions` | Выполняется любое вложенное |
| `none_of` | `conditions` | Не выполняется ни одно вложенное |

Имена типов без неймспейса относятся к `wanderers_journal`. Типы из модов пишутся полностью, например `mymod:moon_phase` ([API: разделы](API-Sections.md#условия-находок)).

## Запись

Подзорная труба записывает то, на что смотрит, в пределах 64 блоков. Находка должна продержаться в поле зрения столько секунд, сколько задаёт серверная `finds.scanTime` (2).

См. также: [Находки](Finds.md), [Файлы данных](Data-Files.md)
