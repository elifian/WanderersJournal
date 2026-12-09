# Данные слухов

Файлы слухов: на что указывает слух, где ищется место и что его рассказывает.

## Файлы

`data/<ns>/wanderers_journal/rumors/<path>.json`; путь файла становится id слуха. `/reload` заменяет всё разом.

```json
{
  "target": {"type": "structure", "id": "#minecraft:village"},
  "dimension": "minecraft:overworld",
  "radius": 160,
  "label": "A village beyond the hills",
  "source": "Heard from a cartographer",
  "visibility": "private",
  "min_distance": 256,
  "max_distance": 2048,
  "weight": 1,
  "expires": 10,
  "triggers": [
    {"type": "villager_trade", "profession": "minecraft:cartographer", "chance": 0.25},
    {"type": "item_use", "item": "minecraft:paper", "consume": true},
    {"type": "advancement", "id": "minecraft:story/enter_the_nether"}
  ]
}
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `target` | объект | обязательно | О чём слух, см. ниже |
| `dimension` | id | `minecraft:overworld` | Где искать; расстояния из другого измерения пересчитываются, как при переходе через портал |
| `radius` | целое 8-4096 | 128 | Радиус круга; настоящее место не дальше 0.7 радиуса от центра |
| `marker` | id типа метки | `wanderers_journal:rumor` | Значок в центре |
| `label` | ключ перевода или текст | нет | Название слуха |
| `source` | ключ перевода или текст | нет | Дополнительная строка подсказки |
| `visibility` | `private`, `team`, `public` | `private` | Кто кроме владельца видит слух |
| `min_distance` | целое | 0 | Ближайшее расстояние от игрока в блоках |
| `max_distance` | целое | нет | Самое дальнее расстояние; не больше `rumors.lookupRange` |
| `weight` | целое от 1 | 1 | Вес, когда одно действие запускает несколько слухов |
| `expires` | целое от 1 | нет | Через сколько игровых дней слух исчезает |
| `triggers` | список | `[]` | Что рассказывает слух |

Места, которые карта игрока уже знает, не считаются.

## Цели

| Тип | Поля |
| --- | --- |
| `structure` | `id`: id строения или `#tag` |
| `biome` | `id`: id биома или `#tag` |
| `positions` | `positions`: список `[x, z]`; берётся ближайшее подходящее |

## Триггеры

У каждого триггера есть `chance` от 0 до 1, по умолчанию 1.

| Тип | Поля | Срабатывает |
| --- | --- | --- |
| `advancement` | `id` | При выполнении достижения |
| `item_use` | `item` (id или `#tag`), `consume` (`false`) | При использовании предмета; с `consume` один предмет тратится вместо обычного действия |
| `villager_trade` | `profession`, `entity` (id или `#tag`), оба необязательны | При сделке с подходящим жителем или торговцем |

Моды добавляют свои типы триггеров, см. [API: разделы](API-Sections.md#триггеры-слухов).

## Встроенный пак

Семь встроенных слухов лежат в датапаке `wanderers_journal:vanilla_rumors`, включённом по умолчанию, с id `wanderers_journal:village`, `outpost`, `monument`, `mansion`, `ancient_city`, `fortress` и `mushroom_fields` (список в разделе [Слухи](Rumours.md#откуда-берутся)). Встроенный `outpost.json`:

```json
{
  "target": {"type": "structure", "id": "minecraft:pillager_outpost"},
  "label": "rumor.wanderers_journal.outpost",
  "source": "rumor.wanderers_journal.outpost.source",
  "radius": 192,
  "min_distance": 384,
  "max_distance": 4096,
  "expires": 20,
  "triggers": [
    {"type": "villager_trade", "chance": 0.2, "profession": "minecraft:cartographer"},
    {"type": "advancement", "id": "minecraft:adventure/voluntary_exile"}
  ]
}
```

- `/datapack disable "wanderers_journal:vanilla_rumors"` их выключает.
- Чтобы изменить какой-то из них, файл кладут по тому же пути, `data/wanderers_journal/wanderers_journal/rumors/<id>.json`, в другой датапак и загружают его после встроенного: `/datapack enable "file/<pack>" after "wanderers_journal:vanilla_rumors"`.

## Как идёт поиск

Место ищется в отдельном потоке, от игрока наружу, только по данным генерации мира. Поток сервера подтверждает найденное в пределах `rumors.lookupTimePerTick` за тик. С включённой `rumors.generateStarts` для ни разу не сгенерированного чанка могут генерироваться начала строений, по чанку за тик, как у `/locate`; редкое строение за неисследованной землёй может искаться десятки секунд. С выключенной в неисследованных землях находится меньше мест. Слух без места отбрасывается, и этот триггер пять минут не срабатывает для игрока.

![Как ставится круг](../images/rumours/search.png)

1. Игрок в момент, когда слух рассказан.
2. `min_distance`.
3. `max_distance`, не дальше `rumors.lookupRange`. Место ищется в кольце между ними, от ближних к дальним.
4. Найденное место. Бледный пунктирный круг вокруг него показывает, насколько может сместиться центр круга: на 0.7 радиуса.
5. Круг на карте.

См. также: [Слухи](Rumours.md), [Команды](Commands.md#слухи)
