package dev.elifian.journal.common.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class IdListSetting extends Setting<Set<ResourceLocation>> {

    public IdListSetting(String key, String comment) {
        super(key, Set.of(), comment);
    }

    @Override
    @Nullable Set<ResourceLocation> parse(Object raw) {
        if (!(raw instanceof List<?> entries)) return null;
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        for (Object entry : entries) {
            ResourceLocation id = entry instanceof String text ? ResourceLocation.tryParse(text) : null;
            if (id == null) return null;
            ids.add(id);
        }
        return Collections.unmodifiableSet(ids);
    }

    @Override
    @Nullable Set<ResourceLocation> read(String text) {
        return parse(Arrays.stream(text.split(",")).map(String::trim).filter(id -> !id.isEmpty()).toList());
    }

    @Override
    String expected() {
        return "a list of ids such as [\"minecraft:the_end\"]";
    }

    @Override
    String text(Set<ResourceLocation> value) {
        return value.stream().map(ResourceLocation::toString).collect(Collectors.joining(", "));
    }

    @Override
    String written(Set<ResourceLocation> value) {
        return value.stream().map(id -> Json5Writer.string(id.toString())).collect(Collectors.joining(", ", "[", "]"));
    }
}
