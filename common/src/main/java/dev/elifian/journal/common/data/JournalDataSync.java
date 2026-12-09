package dev.elifian.journal.common.data;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.JournalData;
import dev.elifian.journal.common.map.MapOwners;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.s2c.JournalDataS2CPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public final class JournalDataSync {

    private static final Map<UUID, String> SENT_OWNERS = new HashMap<>();

    private JournalDataSync() {
    }

    public static void refresh(ServerPlayer player) {
        String owner = MapOwners.keeper(player);
        if (Objects.equals(owner, SENT_OWNERS.get(player.getUUID()))) return;
        if (owner == null) SENT_OWNERS.remove(player.getUUID());
        else SENT_OWNERS.put(player.getUUID(), owner);
        JournalDataStorage storage = JournalDataStorage.get(player.server);
        for (JournalData<?> data : JournalApi.journalData()) send(player, storage, data, owner);
    }

    public static <T> Optional<T> get(ServerPlayer player, JournalData<T> data) {
        String owner = MapOwners.keeper(player);
        if (owner == null) return Optional.empty();
        return JournalDataStorage.get(player.server).get(data, owner, player.server.registryAccess());
    }

    public static <T> boolean update(ServerPlayer player, JournalData<T> data, UnaryOperator<T> change) {
        String owner = MapOwners.keeper(player);
        if (owner == null) return false;
        refresh(player);
        MinecraftServer server = player.server;
        JournalDataStorage storage = JournalDataStorage.get(server);
        Optional<T> current = storage.get(data, owner, server.registryAccess());
        if (current.isEmpty()) return false;
        T value = change.apply(current.get());
        storage.put(data, owner, value, server.registryAccess());
        JournalDataS2CPacket packet = JournalDataS2CPacket.of(data, Optional.of(value));
        for (ServerPlayer reader : server.getPlayerList().getPlayers()) {
            if (owner.equals(SENT_OWNERS.get(reader.getUUID()))) NetworkProtocol.sendIfPresent(reader, packet);
        }
        return true;
    }

    public static void logout(ServerPlayer player) {
        SENT_OWNERS.remove(player.getUUID());
    }

    public static void stop() {
        SENT_OWNERS.clear();
    }

    private static <T> void send(ServerPlayer player, JournalDataStorage storage, JournalData<T> data, @Nullable String owner) {
        Optional<T> value = owner == null ? Optional.empty() : storage.get(data, owner, player.server.registryAccess());
        NetworkProtocol.sendIfPresent(player, JournalDataS2CPacket.of(data, value));
    }
}
