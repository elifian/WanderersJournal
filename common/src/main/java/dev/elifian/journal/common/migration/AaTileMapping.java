package dev.elifian.journal.common.migration;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.elifian.journal.common.map.rules.BiomeTile;
import dev.elifian.journal.common.map.rules.MapRules;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

final class AaTileMapping {

    private static final String TABLE = "/data/wanderers_journal/wanderers_journal/migration/aa_tiles.json";
    private static final String[] VALLEY = {"_valley", "_low"};
    private static final String[] HILLS = {"_mid", "_high"};
    private static final String PEAK = "_peak";

    private final Map<String, ResourceLocation> explicit = new HashMap<>();
    private final Map<String, ResourceLocation> resolved = new HashMap<>();
    private final Registry<Biome> biomes;

    AaTileMapping(MinecraftServer server) {
        biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        try (InputStream stream = AaTileMapping.class.getResourceAsStream(TABLE); Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, JsonElement> entry : new Gson().fromJson(reader, JsonObject.class).entrySet()) {
                explicit.put(entry.getKey(), ResourceLocation.parse(entry.getValue().getAsString()));
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Missing Antique Atlas tile table", exception);
        }
    }

    @Nullable ResourceLocation resolve(String tile) {
        ResourceLocation cached = resolved.get(tile);
        if (cached != null || resolved.containsKey(tile)) return cached;
        ResourceLocation mapped = lookup(tile);
        resolved.put(tile, mapped);
        return mapped;
    }

    private @Nullable ResourceLocation lookup(String tile) {
        ResourceLocation table = explicit.get(tile);
        if (table != null) return table;
        for (String suffix : VALLEY) {
            if (tile.endsWith(suffix)) return biome(tile, suffix).map(BiomeTile::tile).orElse(null);
        }
        for (String suffix : HILLS) {
            if (tile.endsWith(suffix)) return biome(tile, suffix).map(BiomeTile::hillsTile).orElse(null);
        }
        if (tile.endsWith(PEAK)) return biome(tile, PEAK).map(BiomeTile::peaksTile).orElse(null);
        return null;
    }

    private Optional<BiomeTile> biome(String tile, String suffix) {
        ResourceLocation id = ResourceLocation.tryParse(tile.substring(0, tile.length() - suffix.length()));
        if (id == null) return Optional.empty();
        Holder<Biome> holder = biomes.getHolder(ResourceKey.create(Registries.BIOME, id)).orElse(null);
        if (holder == null) return Optional.empty();
        MapRules.Resolved rule = MapRules.current().biome(holder);
        return rule == null ? Optional.empty() : Optional.of(rule.tile());
    }
}
