package dev.elifian.journal.common.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.elifian.journal.common.WanderersJournal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
//#if MC >= 26.1
//$$ import java.nio.file.Path;
//#else
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.data.models.model.ModelLocationUtils;
import net.minecraft.data.models.model.ModelTemplate;
import net.minecraft.data.models.model.ModelTemplates;
import net.minecraft.data.models.model.TextureMapping;
import net.minecraft.data.models.model.TextureSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
//#endif

//#if MC >= 26.1
//$$ /** Item models and definitions; the open journal is a flat slab held like a book, the definition switches by state. */
//$$ public final class JournalItemModels implements DataProvider {
//$$
    //$$ private static final ResourceLocation COMPASS_OVERLAY = WanderersJournal.id("item/compass_overlay");
//$$
    //$$ private final PackOutput.PathProvider models;
    //$$ private final PackOutput.PathProvider items;
//$$
    //$$ public JournalItemModels(PackOutput output) {
        //$$ this.models = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models");
        //$$ this.items = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
    //$$ }
//$$
    //$$ @Override
    //$$ public CompletableFuture<?> run(CachedOutput output) {
        //$$ Map<Path, JsonElement> files = new LinkedHashMap<>();
        //$$ declare((id, model) -> files.put(models.json(id), model), (id, definition) -> files.put(items.json(id), definition));
        //$$ return CompletableFuture.allOf(files.entrySet().stream().map(file -> DataProvider.saveStable(output, file.getValue(), file.getKey())).toArray(CompletableFuture[]::new));
    //$$ }
//$$
    //$$ private static void declare(BiConsumer<ResourceLocation, JsonElement> models, BiConsumer<ResourceLocation, JsonElement> items) {
        //$$ ResourceLocation closed = WanderersJournal.id("item/journal");
        //$$ ResourceLocation withCompass = WanderersJournal.id("item/journal_compass");
        //$$ ResourceLocation opened = WanderersJournal.id("item/journal_open");
        //$$ ResourceLocation openedWithCompass = WanderersJournal.id("item/journal_open_compass");
        //$$ models.accept(closed, flat(closed));
        //$$ models.accept(withCompass, flat(closed, COMPASS_OVERLAY));
        //$$ models.accept(opened, openBook(opened));
        //$$ models.accept(openedWithCompass, openBookWithCompass(opened));
        //$$ JsonObject journal = condition(JournalItems.OPEN_PROPERTY, withCompass(openedWithCompass, opened), withCompass(withCompass, closed));
        //$$ items.accept(WanderersJournal.id("journal"), definition(journal));
        //$$ item(models, items, "map_copy", ResourceLocation.withDefaultNamespace("item/filled_map"));
        //$$ item(models, items, "map_scrap", WanderersJournal.id("item/map_scrap"));
        //$$ item(models, items, "multi_dye", WanderersJournal.id("item/multi_dye"));
    //$$ }
//$$
    //$$ private static void item(BiConsumer<ResourceLocation, JsonElement> models, BiConsumer<ResourceLocation, JsonElement> items, String name, ResourceLocation texture) {
        //$$ ResourceLocation model = WanderersJournal.id("item/" + name);
        //$$ models.accept(model, flat(texture));
        //$$ items.accept(WanderersJournal.id(name), definition(reference(model)));
    //$$ }
//$$
    //$$ private static JsonObject flat(ResourceLocation... layers) {
        //$$ JsonObject textures = new JsonObject();
        //$$ for (int layer = 0; layer < layers.length; layer++) textures.addProperty("layer" + layer, layers[layer].toString());
        //$$ JsonObject model = new JsonObject();
        //$$ model.addProperty("parent", "minecraft:item/generated");
        //$$ model.add("textures", textures);
        //$$ return model;
    //$$ }
//$$
    //$$ private static JsonObject definition(JsonObject model) {
        //$$ JsonObject definition = new JsonObject();
        //$$ definition.add("model", model);
        //$$ return definition;
    //$$ }
//$$
    //$$ private static JsonObject reference(ResourceLocation model) {
        //$$ JsonObject reference = new JsonObject();
        //$$ reference.addProperty("type", "minecraft:model");
        //$$ reference.addProperty("model", model.toString());
        //$$ return reference;
    //$$ }
//$$
    //$$ private static JsonObject withCompass(ResourceLocation compassModel, ResourceLocation plainModel) {
        //$$ JsonObject condition = new JsonObject();
        //$$ condition.addProperty("type", "minecraft:condition");
        //$$ condition.addProperty("property", "minecraft:has_component");
        //$$ condition.addProperty("component", JournalItems.COMPASS_PROPERTY.toString());
        //$$ condition.add("on_true", reference(compassModel));
        //$$ condition.add("on_false", reference(plainModel));
        //$$ return condition;
    //$$ }
//$$
    //$$ private static JsonObject condition(ResourceLocation property, JsonObject whenTrue, JsonObject whenFalse) {
        //$$ JsonObject condition = new JsonObject();
        //$$ condition.addProperty("type", "minecraft:condition");
        //$$ condition.addProperty("property", property.toString());
        //$$ condition.add("on_true", whenTrue);
        //$$ condition.add("on_false", whenFalse);
        //$$ return condition;
    //$$ }
//$$
    //$$ private static JsonObject openBook(ResourceLocation texture) {
        //$$ JsonObject textures = new JsonObject();
        //$$ textures.addProperty("back", texture.withSuffix("_back").toString());
        //$$ textures.addProperty("front", texture.toString());
        //$$ textures.addProperty("particle", texture.toString());
        //$$ JsonObject model = new JsonObject();
        //$$ model.add("textures", textures);
        //$$ model.addProperty("gui_light", "front");
        //$$ JsonObject faces = new JsonObject();
        //$$ faces.add("south", face("#front", 0, 0, 16, 16));
        //$$ faces.add("north", face("#back", 16, 0, 0, 16));
        //$$ faces.add("east", face("#back", 0, 0, 1, 16));
        //$$ faces.add("west", face("#back", 15, 0, 16, 16));
        //$$ faces.add("up", face("#back", 0, 0, 16, 1));
        //$$ faces.add("down", face("#back", 0, 15, 16, 16));
        //$$ JsonArray elements = new JsonArray();
        //$$ elements.add(element(vector(0, 0, 7.5f), vector(16, 16, 8.5f), faces));
        //$$ model.add("elements", elements);
        //$$ JsonObject display = new JsonObject();
        //$$ display.add("ground", transform(vector(0, 0, 0), vector(0, 2, 0), 0.5f));
        //$$ display.add("head", transform(vector(0, 180, 0), vector(0, 13, 7), 1));
        //$$ display.add("thirdperson_righthand", transform(vector(0, 0, 0), vector(0, 3, 1), 0.55f));
        //$$ display.add("firstperson_righthand", transform(vector(0, -90, 25), vector(1.13f, 3.2f, 1.13f), 0.68f));
        //$$ JsonObject fixed = new JsonObject();
        //$$ fixed.add("rotation", vector(0, 180, 0));
        //$$ fixed.add("scale", vector(1, 1, 1));
        //$$ display.add("fixed", fixed);
        //$$ model.add("display", display);
        //$$ return model;
    //$$ }
//$$
    //$$ private static JsonObject openBookWithCompass(ResourceLocation texture) {
        //$$ JsonObject model = openBook(texture);
        //$$ model.getAsJsonObject("textures").addProperty("compass", COMPASS_OVERLAY.toString());
        //$$ JsonObject faces = new JsonObject();
        //$$ faces.add("south", face("#compass", 0, 0, 16, 16));
        //$$ model.getAsJsonArray("elements").add(element(vector(0, 0, 8.5f), vector(16, 16, 8.5f), faces));
        //$$ return model;
    //$$ }
//$$
    //$$ private static JsonObject element(JsonArray from, JsonArray to, JsonObject faces) {
        //$$ JsonObject element = new JsonObject();
        //$$ element.add("from", from);
        //$$ element.add("to", to);
        //$$ element.add("faces", faces);
        //$$ return element;
    //$$ }
//$$
    //$$ private static JsonObject face(String texture, float... uv) {
        //$$ JsonObject face = new JsonObject();
        //$$ face.add("uv", vector(uv));
        //$$ face.addProperty("texture", texture);
        //$$ return face;
    //$$ }
//$$
    //$$ private static JsonObject transform(JsonArray rotation, JsonArray translation, float scale) {
        //$$ JsonObject transform = new JsonObject();
        //$$ transform.add("rotation", rotation);
        //$$ transform.add("translation", translation);
        //$$ transform.add("scale", vector(scale, scale, scale));
        //$$ return transform;
    //$$ }
//$$
    //$$ private static JsonArray vector(float... values) {
        //$$ JsonArray vector = new JsonArray();
        //$$ for (float value : values) vector.add(value);
        //$$ return vector;
    //$$ }
//$$
    //$$ @Override
    //$$ public String getName() {
        //$$ return "Wanderer's Journal item models";
    //$$ }
//$$ }
//#else
/** Item models; the open journal is a flat slab held like a book, the closed one switches by item properties. */
public final class JournalItemModels implements DataProvider {

    private static final ModelTemplate OPEN_BOOK = new ModelTemplate(Optional.empty(), Optional.empty(), TextureSlot.FRONT, TextureSlot.BACK, TextureSlot.PARTICLE);
    private static final ResourceLocation COMPASS_OVERLAY = WanderersJournal.id("item/compass_overlay");

    private final PackOutput.PathProvider paths;

    public JournalItemModels(PackOutput output) {
        this.paths = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        Map<ResourceLocation, Supplier<JsonElement>> models = new LinkedHashMap<>();
        declare(models::put);
        return CompletableFuture.allOf(models.entrySet().stream().map(model -> DataProvider.saveStable(output, model.getValue().get(), paths.json(model.getKey()))).toArray(CompletableFuture[]::new));
    }

    private static void declare(BiConsumer<ResourceLocation, Supplier<JsonElement>> models) {
        Item journal = JournalItems.journal();
        ResourceLocation closed = ModelLocationUtils.getModelLocation(journal);
        ResourceLocation withCompass = ModelTemplates.TWO_LAYERED_ITEM.create(ModelLocationUtils.getModelLocation(journal, "_compass"), TextureMapping.layered(TextureMapping.getItemTexture(journal), COMPASS_OVERLAY), models);
        ResourceLocation openTexture = TextureMapping.getItemTexture(journal, "_open");
        TextureMapping open = new TextureMapping()
                .put(TextureSlot.FRONT, openTexture)
                .put(TextureSlot.BACK, TextureMapping.getItemTexture(journal, "_open_back"))
                .put(TextureSlot.PARTICLE, openTexture);
        ResourceLocation opened = OPEN_BOOK.create(ModelLocationUtils.getModelLocation(journal, "_open"), open, models, JournalItemModels::openBook);
        ResourceLocation openedWithCompass = OPEN_BOOK.create(ModelLocationUtils.getModelLocation(journal, "_open_compass"), open, models, JournalItemModels::openBookWithCompass);
        ModelTemplates.FLAT_ITEM.create(closed, TextureMapping.layer0(journal), models,
                (id, textures) -> closedJournal(id, textures, withCompass, opened, openedWithCompass));
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(JournalItems.mapCopyItem()), TextureMapping.layer0(Items.FILLED_MAP), models);
        flat(models, JournalItems.mapScrapItem());
        flat(models, JournalItems.multiDyeItem());
    }

    private static void flat(BiConsumer<ResourceLocation, Supplier<JsonElement>> models, Item item) {
        ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(item), TextureMapping.layer0(item), models);
    }

    private static JsonObject closedJournal(ResourceLocation id, Map<TextureSlot, ResourceLocation> textures, ResourceLocation withCompass, ResourceLocation opened, ResourceLocation openedWithCompass) {
        JsonObject model = ModelTemplates.FLAT_ITEM.createBaseTemplate(id, textures);
        JsonArray overrides = new JsonArray();
        overrides.add(override(withCompass, JournalItems.COMPASS_PROPERTY));
        overrides.add(override(opened, JournalItems.OPEN_PROPERTY));
        overrides.add(override(openedWithCompass, JournalItems.OPEN_PROPERTY, JournalItems.COMPASS_PROPERTY));
        model.add("overrides", overrides);
        return model;
    }

    private static JsonObject override(ResourceLocation model, ResourceLocation... properties) {
        JsonObject predicate = new JsonObject();
        for (ResourceLocation property : properties) predicate.addProperty(property.toString(), 1);
        JsonObject override = new JsonObject();
        override.add("predicate", predicate);
        override.addProperty("model", model.toString());
        return override;
    }

    private static JsonObject openBook(ResourceLocation id, Map<TextureSlot, ResourceLocation> textures) {
        JsonObject model = OPEN_BOOK.createBaseTemplate(id, textures);
        model.addProperty("gui_light", "front");
        JsonObject faces = new JsonObject();
        faces.add("south", face("#front", 0, 0, 16, 16));
        faces.add("north", face("#back", 16, 0, 0, 16));
        faces.add("east", face("#back", 0, 0, 1, 16));
        faces.add("west", face("#back", 15, 0, 16, 16));
        faces.add("up", face("#back", 0, 0, 16, 1));
        faces.add("down", face("#back", 0, 15, 16, 16));
        JsonArray elements = new JsonArray();
        elements.add(element(vector(0, 0, 7.5f), vector(16, 16, 8.5f), faces));
        model.add("elements", elements);
        JsonObject display = new JsonObject();
        display.add("ground", transform(vector(0, 0, 0), vector(0, 2, 0), 0.5f));
        display.add("head", transform(vector(0, 180, 0), vector(0, 13, 7), 1));
        display.add("thirdperson_righthand", transform(vector(0, 0, 0), vector(0, 3, 1), 0.55f));
        display.add("firstperson_righthand", transform(vector(0, -90, 25), vector(1.13f, 3.2f, 1.13f), 0.68f));
        JsonObject fixed = new JsonObject();
        fixed.add("rotation", vector(0, 180, 0));
        fixed.add("scale", vector(1, 1, 1));
        display.add("fixed", fixed);
        model.add("display", display);
        return model;
    }

    /** The overlay texture has no {@link TextureSlot}, since vanilla keeps the slot factory private. */
    private static JsonObject openBookWithCompass(ResourceLocation id, Map<TextureSlot, ResourceLocation> textures) {
        JsonObject model = openBook(id, textures);
        model.getAsJsonObject("textures").addProperty("compass", COMPASS_OVERLAY.toString());
        JsonObject faces = new JsonObject();
        faces.add("south", face("#compass", 0, 0, 16, 16));
        model.getAsJsonArray("elements").add(element(vector(0, 0, 8.5f), vector(16, 16, 8.5f), faces));
        return model;
    }

    private static JsonObject element(JsonArray from, JsonArray to, JsonObject faces) {
        JsonObject element = new JsonObject();
        element.add("from", from);
        element.add("to", to);
        element.add("faces", faces);
        return element;
    }

    private static JsonObject face(String texture, float... uv) {
        JsonObject face = new JsonObject();
        face.add("uv", vector(uv));
        face.addProperty("texture", texture);
        return face;
    }

    private static JsonObject transform(JsonArray rotation, JsonArray translation, float scale) {
        JsonObject transform = new JsonObject();
        transform.add("rotation", rotation);
        transform.add("translation", translation);
        transform.add("scale", vector(scale, scale, scale));
        return transform;
    }

    private static JsonArray vector(float... values) {
        JsonArray vector = new JsonArray();
        for (float value : values) vector.add(value);
        return vector;
    }

    @Override
    public String getName() {
        return "Wanderer's Journal item models";
    }
}
//#endif
