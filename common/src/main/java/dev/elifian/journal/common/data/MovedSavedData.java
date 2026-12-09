//#file-if MC >= 26.1
package dev.elifian.journal.common.data;

import dev.elifian.journal.common.WanderersJournal;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;

public final class MovedSavedData {

    private MovedSavedData() {
    }

    public static <T extends SavedData> T computeIfAbsent(ServerLevel level, SavedDataType<T> type, String legacyName) {
        SavedDataStorage storage = level.getDataStorage();
        T data = storage.get(type);
        if (data != null) return data;
        Path legacy = legacyFolder(level).resolve(legacyName + ".dat");
        data = Files.isRegularFile(legacy) ? readLegacy(level, storage, type, legacy) : null;
        if (data == null) {
            data = type.constructor().get();
        } else {
            data.setDirty();
        }
        storage.set(type, data);
        return data;
    }

    private static <T extends SavedData> T readLegacy(ServerLevel level, SavedDataStorage storage, SavedDataType<T> type, Path legacy) {
        try {
            CompoundTag tag = storage.readTagFromDisk(legacy, type.dataFixType(), SharedConstants.getCurrentVersion().dataVersion().version());
            T data = type.codec().parse(level.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("data")).resultOrPartial(WanderersJournal.LOGGER::error).orElse(null);
            if (data != null) WanderersJournal.LOGGER.info("Moved {} into {}", legacy, type.id());
            return data;
        } catch (IOException exception) {
            WanderersJournal.LOGGER.error("Failed to read {}", legacy, exception);
            return null;
        }
    }

    private static Path legacyFolder(ServerLevel level) {
        Path root = level.getServer().getWorldPath(LevelResource.ROOT);
        ResourceKey<Level> dimension = level.dimension();
        if (dimension == Level.OVERWORLD) return root.resolve("data");
        if (dimension == Level.NETHER) return root.resolve("DIM-1").resolve("data");
        if (dimension == Level.END) return root.resolve("DIM1").resolve("data");
        return root.resolve("dimensions").resolve(dimension.identifier().getNamespace()).resolve(dimension.identifier().getPath()).resolve("data");
    }
}
