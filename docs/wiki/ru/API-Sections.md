# API: разделы

Что можно добавить на экран дневника: разделы со вкладками, формы вкладок, поля бестиария, источники фото, условия находок и триггеры слухов. Разделы, формы вкладок и поля бестиария живут на клиенте и идут в порядке регистрации.

Примеры написаны с именами Minecraft 1.21.1. На 26.x `ResourceLocation` называется `Identifier`, а `GuiGraphics` называется `GuiGraphicsExtractor`; в остальном API тот же.

## Разделы

`JournalSection` описывает вкладку дневника со своими страницами. Она регистрируется на клиенте через `JournalApi.registerSection`.

| Метод | По умолчанию | Значение |
| --- | --- | --- |
| `id()` | | Id раздела |
| `title()` | | Подсказка вкладки |
| `tab()` | | Форма вкладки |
| `tabEdge()` | `RIGHT` | Край книги: `LEFT`, `RIGHT`, `TOP` или `BOTTOM` |
| `icon()` | `null` | Текстура значка вкладки |
| `layout()` | | `WIDE`: один лист на обе страницы; `SPREAD`: две страницы, листаются постранично |
| `shown()` | `true` | Спрашивается при каждом открытии дневника |
| `hidesCompass()` | `false` | Компас закрыл бы здесь элементы управления |
| `pages()` | 1 | Число страниц раздела `SPREAD`; на развороте две |
| `open(left, top, width, height)` | | Вызывается при показе раздела и при изменении размера, с областью содержимого |
| `close()` | | Вызывается при скрытии |
| `render(graphics, page, mouseX, mouseY, partialTick)` | | Рисует страницу |
| `mouseClicked`, `mouseReleased`, `mouseDragged`, `mouseScrolled`, `keyPressed`, `charTyped` | `false` | Ввод; возвращает `true`, если событие обработано |

```java
public final class LedgerSection implements JournalSection {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("mymod", "ledger");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component title() {
        return Component.translatable("section.mymod.ledger");
    }

    @Override
    public TabShape tab() {
        return TabShape.of(ResourceLocation.fromNamespaceAndPath("wanderers_journal", "round"));
    }

    @Override
    public SectionLayout layout() {
        return SectionLayout.SPREAD;
    }

    @Override
    public int pages() {
        return 4;
    }

    @Override
    public void open(int left, int top, int width, int height) {
    }

    @Override
    public void render(GuiGraphics graphics, int page, int mouseX, int mouseY, float partialTick) {
        graphics.drawString(Minecraft.getInstance().font, "Page " + (page + 1), 0, 0, 0xFF2E2021, false);
    }
}

JournalApi.registerSection(new LedgerSection());
```

## Формы вкладок

`TabShape(id, texture, x, iconLift)`, зарегистрированная через `registerTabShape`, заменяет форму с тем же id; файл пака с тем же id побеждает обе ([Облик дневника](Journal-Look.md#формы-вкладок)). `TabShape.of(id)` для неизвестного id возвращает `straight`.

```java
public static final TabShape RIBBON = new TabShape(ResourceLocation.fromNamespaceAndPath("mymod", "ribbon"), ResourceLocation.fromNamespaceAndPath("mymod", "textures/gui/journal/tabs/ribbon.png"), -10, 1);

JournalApi.registerTabShape(RIBBON);
```

## Поля бестиария

`BestiaryField` добавляет блок на каждую страницу бестиария: `id()`, `order()`, `height(entry, width)` и `render(graphics, entry, x, y, width, mouseX, mouseY)`. `BestiaryEntry` несёт id существа, описание, биомы, измерения, дроп, здоровье, атаку, опасность, черты и необязательную `category` из [файлов бестиария](Bestiary-Data.md).

## Источники фото

`PhotoSource` позволяет фотографиям другого мода заполнять бестиарий, находки и альбом. Он регистрируется на обеих сторонах. Если есть хоть один источник, страницы бестиария открываются фотографией, а не убийством.

| Метод | Значение |
| --- | --- |
| `accepts(stack)` | Фотография ли этого источника в стаке |
| `photographs(stack)` | Фотографии в стаке, для альбомов или стопок отпечатков; по умолчанию сам стак |
| `take(inventory, slot, index)` | Забирает одну фотографию; по умолчанию отделяет одну из слота |
| `depicted(stack)` | Существа на фотографии |
| `view(stack)` | Где снято, как `PhotoView` |
| `render(graphics, stack, x, y, size)` | Рисует её |

Методы запросов должны быть дешёвыми, без побочных эффектов и работать на обеих сторонах. Встроенный источник один: Exposure на 1.21.1.

## Условия находок

Тип условия задаётся как `FindCondition` (`type()`, `test(Sight)`) с `MapCodec` и регистрируется на обеих сторонах до загрузки данных. Файлы затем пишут его полным id ([Данные находок](Finds-Data.md#условия)).

```java
public record Night() implements FindCondition {
    public static final ResourceLocation TYPE = ResourceLocation.fromNamespaceAndPath("mymod", "night");
    public static final MapCodec<Night> CODEC = MapCodec.unit(Night::new);

    @Override
    public ResourceLocation type() {
        return TYPE;
    }

    @Override
    public boolean test(Sight sight) {
        return sight.dayTime().isPresent() && sight.dayTime().getAsInt() >= 13000 && sight.dayTime().getAsInt() < 23000;
    }
}

JournalApi.registerFindCondition(Night.TYPE, Night.CODEC);
```

`Sight` хранит измерение, позицию и необязательные биом, время суток и погоду того, на что смотрят или что сфотографировано.

## Триггеры слухов

Тип триггера задаётся record-ом `RumorTrigger` с `MapCodec` и регистрируется до загрузки датапаков. Файлы слухов ссылаются на него по id, а мод, который его добавил, запускает его из своего события.

```java
public record OnFishing(float chance) implements RumorTrigger {
    public static final ResourceLocation TYPE = ResourceLocation.fromNamespaceAndPath("mymod", "fishing");
    public static final MapCodec<OnFishing> CODEC = RumorTrigger.CHANCE.optionalFieldOf("chance", 1.0f).xmap(OnFishing::new, OnFishing::chance);

    @Override
    public ResourceLocation type() {
        return TYPE;
    }
}

JournalApi.registerRumorTrigger(OnFishing.TYPE, OnFishing.CODEC);
JournalApi.fireRumorTrigger(player, trigger -> trigger instanceof OnFishing);
```

Файл тогда указывает `{"type": "mymod:fishing", "chance": 0.1}`. `fireRumorTrigger` проверяет шанс каждого триггера, выбирает один слух по весу и возвращает рассказавший триггер или `null`.

См. также: [API](API.md), [Облик дневника](Journal-Look.md)
