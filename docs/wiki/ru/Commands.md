# Команды

Все команды начинаются с `/journal` и требуют прав оператора (уровень 2). Цели пишутся обычными селекторами (`@p`, `@a`, ники).

## Метки

| Команда | Действие |
| --- | --- |
| `/journal marker add <type> <x z> world [tag] [label]` | Поставить общую серверную метку |
| `/journal marker add <type> <x z> <owners> private\|team\|public [tag] [label]` | Поставить по метке каждому из игроков |
| `/journal marker remove <uuid>` | Удалить одну метку |
| `/journal marker clear <tag>` | Удалить все метки с этим тегом у всех владельцев |
| `/journal marker clear <tag> world` | Удалить серверные метки с этим тегом |
| `/journal marker clear <tag> <players>` | Удалить метки этих игроков с этим тегом |

В `<type>` пишется id типа метки, например `wanderers_journal:house` ([Метки](Markers.md#типы)). Тег не длиннее 32 символов. Если у того же владельца уже есть метка с этим тегом ближе 8 блоков, новая не ставится.

```
/journal marker add wanderers_journal:house 120 -340 world town "Town hall"
/journal marker clear town world
```

## Карта

`/journal map reveal <radius>` открывает все чанки в радиусе `radius` (1-128) чанков вокруг того, кто вызвал команду, на той карте, в которую он рисует. Команда не сработает в игнорируемом измерении, без дневника при знании `journal` и пока карта не готова.

```
/journal map reveal 16
```

## Атлас

`/journal atlas give <targets> <id>` выдаёт каждой цели новый дневник, привязанный к Antique Atlas с этим номером. Если инвентарь полон, дневник выпадет на землю. См. [Antique Atlas](Antique-Atlas.md).

```
/journal atlas give Steve 3
```

## Бестиарий и находки

Синтаксис у двух каталогов общий, только `bestiary` меняется на `finds`.

| Команда | Действие |
| --- | --- |
| `/journal bestiary discover <targets> all` | Открыть все страницы |
| `/journal bestiary discover <targets> chapter <chapter>` | Открыть все страницы главы |
| `/journal bestiary discover <targets> <id>` | Открыть одну страницу |
| `/journal bestiary forget <targets> all\|chapter <chapter>\|<id>` | Закрыть страницы; вклеенные фото возвращаются в инвентарь |
| `/journal bestiary list <target> [found\|missing]` | Список открытых (по умолчанию) или закрытых страниц |
| `/journal bestiary count <target>` | Сколько страниц открыто у игрока |

Главы бестиария называются по id измерений, плюс есть `wanderers_journal:bestiary_other`. Главы находок называются по видам, например `wanderers_journal:plants`.

```
/journal bestiary discover @a minecraft:creeper
/journal finds list @p missing
```

## Альбом

`/journal album forget <targets>` вырывает все страницы альбомов целей и возвращает фотографии.

## Слухи

| Команда | Действие |
| --- | --- |
| `/journal rumors tell <targets> <rumor>` | Рассказать слух; место ищется в следующие тики |
| `/journal rumors forget <targets> all\|<rumor>` | Убрать слухи |
| `/journal rumors list <target>` | Слухи игрока с их местами |

```
/journal rumors tell @p wanderers_journal:village
```

Если ни одного файла слухов не загружено, команда так и скажет: встроенный пак включается через `/datapack enable "wanderers_journal:vanilla_rumors"`, а файлы можно добавить датапаком.

См. также: [Настройки](Configuration.md), [Метки](Markers.md)
