package dev.elifian.journal.common.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.elifian.journal.common.WanderersJournal;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

/** Client JSON file in {@code gameDirectory/config} with entries keyed by world. */
public final class WorldJsonStore {

    private final String file;
    private final String subject;
    private @Nullable JsonObject entries;

    public WorldJsonStore(String file, String subject) {
        this.file = file;
        this.subject = subject;
    }

    public JsonObject entries() {
        if (entries != null) return entries;
        entries = new JsonObject();
        Path path = path();
        if (!Files.exists(path)) return entries;
        try (Reader reader = Files.newBufferedReader(path)) {
            entries = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | RuntimeException exception) {
            WanderersJournal.LOGGER.warn("Could not read {}", subject, exception);
        }
        return entries;
    }

    /** The entry for the current world, falling back to its {@link #legacyWorld()} key. */
    public @Nullable JsonElement stored(UnaryOperator<String> key) {
        JsonObject loaded = entries();
        JsonElement saved = loaded.get(key.apply(world()));
        String legacy = legacyWorld();
        return saved == null && legacy != null ? loaded.get(key.apply(legacy)) : saved;
    }

    public void save() {
        try {
            Files.writeString(path(), entries().toString());
        } catch (IOException exception) {
            WanderersJournal.LOGGER.warn("Could not save {}", subject, exception);
        }
    }

    private Path path() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve(file);
    }

    public static Path clientRoot() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve(WanderersJournal.MOD_ID);
    }

    public static String world() {
        Minecraft minecraft = Minecraft.getInstance();
        IntegratedServer world = minecraft.getSingleplayerServer();
        if (world != null) {
            return "save:" + world.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        }
        ServerData server = minecraft.getCurrentServer();
        if (server == null) return "server:";
        if (server.isLan()) return "lan:" + server.ip.substring(0, server.ip.lastIndexOf(':')) + "|" + server.name;
        return "server:" + server.ip;
    }

    public static @Nullable String legacyWorld() {
        IntegratedServer world = Minecraft.getInstance().getSingleplayerServer();
        return world == null ? null : "world:" + world.getWorldData().getLevelName();
    }
}
