package dev.elifian.journal.common.config;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class IdChoiceSetting extends Setting<ResourceLocation> {

    private final Supplier<List<ResourceLocation>> choices;
    private final Function<ResourceLocation, Component> name;

    public IdChoiceSetting(String key, ResourceLocation fallback, String comment, Supplier<List<ResourceLocation>> choices, Function<ResourceLocation, Component> name) {
        super(key, fallback, comment);
        this.choices = choices;
        this.name = name;
    }

    public List<String> choices() {
        return choices.get().stream().map(ResourceLocation::toString).toList();
    }

    public Component name(String value) {
        ResourceLocation id = ResourceLocation.tryParse(value);
        return id == null ? Component.literal(value) : name.apply(id);
    }

    @Override
    @Nullable ResourceLocation parse(Object raw) {
        return raw instanceof String text ? ResourceLocation.tryParse(text) : null;
    }

    @Override
    @Nullable ResourceLocation read(String text) {
        return parse(text.trim());
    }

    @Override
    String expected() {
        return "an id such as \"" + defaultText() + "\"";
    }

    @Override
    String written(ResourceLocation value) {
        return Json5Writer.string(value.toString());
    }
}
