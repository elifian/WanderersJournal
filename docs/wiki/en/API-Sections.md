# API: Sections

Adding to the journal screen: sections with tabs, tab shapes, bestiary fields, photo sources, find conditions and rumour triggers. Sections, tab shapes and bestiary fields are client side and kept in registration order.

Examples use Minecraft 1.21.1 names. On 26.x, `ResourceLocation` is `Identifier` and `GuiGraphics` is `GuiGraphicsExtractor`; the API is otherwise the same.

## Sections

A `JournalSection` is a tab of the journal with its own pages. It is registered on the client with `JournalApi.registerSection`.

| Method | Default | Meaning |
| --- | --- | --- |
| `id()` | | Section id |
| `title()` | | Tab tooltip |
| `tab()` | | Tab shape |
| `tabEdge()` | `RIGHT` | `LEFT`, `RIGHT`, `TOP` or `BOTTOM` edge of the book |
| `icon()` | `null` | Tab icon texture |
| `layout()` | | `WIDE`: one sheet over both pages; `SPREAD`: two pages turned page by page |
| `shown()` | `true` | Asked each time the journal opens |
| `hidesCompass()` | `false` | The compass would cover controls here |
| `pages()` | 1 | Page count of a `SPREAD` section; two show per spread |
| `open(left, top, width, height)` | | Called when the section shows and on resize, with its content area |
| `close()` | | Called when it hides |
| `render(graphics, page, mouseX, mouseY, partialTick)` | | Draws a page |
| `mouseClicked`, `mouseReleased`, `mouseDragged`, `mouseScrolled`, `keyPressed`, `charTyped` | `false` | Input; returns `true` when handled |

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

## Tab shapes

`TabShape(id, texture, x, iconLift)` registered with `registerTabShape` replaces the shape with that id; a pack file with the same id wins over both ([Journal Look](Journal-Look.md#tab-shapes)). `TabShape.of(id)` falls back to `straight` for an unknown id.

```java
public static final TabShape RIBBON = new TabShape(ResourceLocation.fromNamespaceAndPath("mymod", "ribbon"), ResourceLocation.fromNamespaceAndPath("mymod", "textures/gui/journal/tabs/ribbon.png"), -10, 1);

JournalApi.registerTabShape(RIBBON);
```

## Bestiary fields

A `BestiaryField` adds a block to every bestiary page: `id()`, `order()`, `height(entry, width)` and `render(graphics, entry, x, y, width, mouseX, mouseY)`. `BestiaryEntry` carries the creature id, description, biomes, dimensions, drops, health, attack, danger, traits and the optional `category` from [bestiary files](Bestiary-Data.md).

## Photo sources

A `PhotoSource` lets photographs of another mod fill the bestiary, finds and album. It is registered on both sides. With at least one source, bestiary pages open by photograph instead of by kill.

| Method | Meaning |
| --- | --- |
| `accepts(stack)` | Whether the stack is a photograph of this source |
| `photographs(stack)` | Photographs a stack holds, for albums or stacks of prints; default the stack itself |
| `take(inventory, slot, index)` | Removes one photograph; default splits one off the slot |
| `depicted(stack)` | Creatures on the photograph |
| `view(stack)` | Where it was taken, as `PhotoView` |
| `render(graphics, stack, x, y, size)` | Draws it |

Query methods must be cheap, free of side effects, and work on both sides. The shipped source is Exposure on 1.21.1.

## Find conditions

A condition type is a `FindCondition` (`type()`, `test(Sight)`) with a `MapCodec`, registered on both sides before data loads. Files then use it by its full id ([Finds Data](Finds-Data.md#conditions)).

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

`Sight` holds the dimension, position, and optional biome, day time and weather of what is looked at or photographed.

## Rumour triggers

A trigger type is a `RumorTrigger` record with a `MapCodec`, registered before datapacks load. Rumour files use it by id, and the mod that adds it fires it from its own event.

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

A file then lists `{"type": "mymod:fishing", "chance": 0.1}`. `fireRumorTrigger` rolls each trigger's chance, picks one rumour by weight and returns the trigger that told it, or `null`.

See also: [API](API.md), [Journal Look](Journal-Look.md)
