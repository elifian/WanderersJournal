# Облик дневника

Файлы ресурспака, которые меняют сам дневник: типы меток, штриховки глав, формы вкладок, шрифты, значки уведомлений, стили линий и палитра пера. Плюс теги предметов для чернил и компаса.

## Типы меток

`assets/<ns>/wanderers_journal/markers/<name>.json`; id `<ns>:<name>`. Встроенный `house.json`:

```json
{"icon": "wanderers_journal:textures/gui/markers/house.png", "name": "marker.wanderers_journal.type.house", "order": 1}
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `icon` | текстура | нет | Значок на карте |
| `name` | ключ перевода | обязательно | Название в выборе типа |
| `order` | целое | обязательно | Место в выборе типа |
| `kind` | `icon` или `text` | `icon` | `text` пишет само название (встроенная «Надпись») |
| `picker` | логическое | `true` | `false` убирает тип из выбора |

Встроенные id: `wanderers_journal:flag`, `house`, `cave`, `portal`, `grave` («Смерть»), `skull`, `cross`, `question`, `title` и `rumor` для кругов слухов. Неизвестный тип рисуется флагом.

![Выбор типа метки](../images/look/marker_types.png)

Типы идут по `order`: 1 флаг (0), 2 дом (1), 3 пещера (2), 4 портал (3), 5 могила (4), 6 череп (5). Стрелки листают дальше к кресту, вопросу и надписи.

## Штриховки глав

Бестиарий и находки различают главы штриховкой, файлы `assets/<ns>/wanderers_journal/hatches/<name>.json`. Встроенные `overworld.json` и `plants.json`:

```json
{"dimensions": ["minecraft:overworld"], "textures": ["wanderers_journal:textures/gui/journal/hatch/overworld/arrows.png"]}
```

```json
{"chapters": ["wanderers_journal:plants"], "textures": ["wanderers_journal:textures/gui/journal/hatch/plants/flowers.png"]}
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `textures` | список текстур | обязательно, не пустой | Картинки штриховки 32x16 |
| `dimensions` | список id | `[]` | Главы бестиария (измерения), которые их берут |
| `chapters` | список id | `[]` | Другие главы (виды находок, `wanderers_journal:bestiary_other`) |
| `wash_color` | `#RRGGBB` | берётся из текстуры | Цвет подложки под штриховкой |
| `wash_alpha` | 0-1 | 0.3 | Сила подложки |

Набор `wanderers_journal:default` обслуживает главы, не названные ни в одном файле. Клиентская `chapters.style` выбирает штриховку, яркую штриховку или просто цвета; `chapters.hatches` задаёт список текстур для всех глав сразу.

## Формы вкладок

`assets/<ns>/wanderers_journal/tab_shapes/<path>.json`; id `<ns>:<path>`. Встроенные: `wanderers_journal:round`, `notch` (вкладки меток) и `straight`.

```json
{"texture": "mypack:textures/gui/journal/tabs/ribbon.png", "x": -10, "icon_lift": 1}
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `texture` | текстура | `<ns>:textures/gui/journal/tabs/<path>.png` | Рисунок вкладки в двойном размере, как вкладка левого края |
| `x` | целое | -10 | Позиция спрайта относительно обложки |
| `icon_lift` | целое | 1 | На сколько пикселей рисунка поднят значок |

Правый край отражает рисунок, верх и низ поворачивают; крайний правый столбец растягивается до бумаги. Где спрайт непрозрачен, вкладка уходит под бумагу, а непрозрачный контур определяет, насколько она торчит.

## Шрифты

Кнопка `interface.font` перебирает шрифты: встроенные `wanderers_journal:pixel`, `script` и `vanilla` и любые из `assets/<ns>/wanderers_journal/typefaces/<path>.json`:

```json
{"font": "mypack:journal_hand", "name": "font.mypack.journal_hand", "order": 100}
```

| Поле | Тип | По умолчанию | Значение |
| --- | --- | --- | --- |
| `font` | id шрифта | обязательно | Ванильное описание шрифта, здесь `assets/mypack/font/journal_hand.json`; `minecraft:uniform` тоже подходит |
| `name` | ключ перевода или текст | обязательно | Подпись на кнопке |
| `order` | целое | 100 | Порядок; встроенные берут 0-2 |

Шрифт без файла пропускается с предупреждением. Глифы стоят на 9-единичной строке игрового шрифта: подъём 7-8 и высота до 9 не дают строкам наползать.

## Значки уведомлений

`assets/wanderers_journal/wanderers_journal/notice_icons/<slot>.json`, только в неймспейсе `wanderers_journal`: предмет или спрайт 16x16.

```json
{"item": "minecraft:ink_sac"}
```

```json
{"sprite": "wanderers_journal:textures/gui/journal/buttons/tools/pen.png"}
```

| Слот | Встроенный значок |
| --- | --- |
| `journal` | дневник |
| `ink` | чернильный мешок |
| `markers` | вкладка меток |
| `lines` | перо |
| `scraps` | ножницы |
| `map` | вкладка карты |
| `rumor` | дневник |
| `target` | компас |
| `discovery` (новые страницы бестиария и находок) | дневник |
| `export` (картинка карты в работе) | экспорт карты |

Слот без файла сохраняет встроенный значок.

## Стили линий

Файлы датапака `data/<ns>/wanderers_journal/stroke_styles/<path>.json`:

```json
{"dash": 6, "gap": 2, "order": 10}
```

- `dash` и `gap` задают длины 0-64; `gap` 0 даёт сплошную, `dash` 0 даёт точки. `order` задаёт порядок перебора клавишей стиля.
- Встроенные: `wanderers_journal:solid` (0/0, порядок 0), `dashed` (4/3, порядок 1), `dotted` (0/2, порядок 2). Файл со встроенным id его заменяет.
- Название берётся из ключа `stroke.<ns>.style.<path>`, а без него показывается путь. Сервер рассылает свои стили всем игрокам; линия, чьего стиля больше нет, рисуется сплошной.

![Стили линий на карте](../images/look/line_styles.png)

1. `solid`. 2. `dashed`. 3. `dotted`. 4. `dashed` большей толщины.

## Палитра пера

`assets/wanderers_journal/wanderers_journal/pen_palette.json`:

```json
{"default": "#2E2021", "colors": ["#F9FFFE", "#F9801D"]}
```

`default` задаёт цвет нового пера, `colors` перечисляет цвета, которые перебирают `[` и `]`; оба поля необязательны. Во встроенной палитре чернила дневника и 16 цветов красителей. Чернила тратятся по ближайшему цвету красителя независимо от палитры.

## Предметы чернил и компаса

Теги предметов, задаются датапаком:

| Тег | Во встроенном | Действие |
| --- | --- | --- |
| `wanderers_journal:ink/<colour>` (16 цветов красителей) | `#c:dyes/<colour>` | Один краситель этого цвета |
| `wanderers_journal:ink/prismatic` | Призматические чернила | `drawing.multiDyeMultiplier` красителей каждого цвета |
| `wanderers_journal:journal_compasses` | `minecraft:compass` | Крепится к дневнику |

См. также: [Бумага карты](Map-Paper.md), [API: разделы](API-Sections.md#формы-вкладок)
