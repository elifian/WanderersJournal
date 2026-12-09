package dev.elifian.journal.common.map;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

final class MemberLog {

    private final MapFiles files;
    private final Map<UUID, String> owners = new HashMap<>();
    private final Map<UUID, String> ownersView = Collections.unmodifiableMap(owners);
    private boolean dirty;

    MemberLog(MapFiles files) {
        this.files = files;
        Map<UUID, String> stored = files.read(files.members(), MemberLog::readOwners);
        if (stored != null) owners.putAll(stored);
    }

    @Nullable String swap(UUID player, String owner) {
        String previous = owners.put(player, owner);
        if (!owner.equals(previous)) dirty = true;
        return previous;
    }

    Map<UUID, String> owners() {
        return ownersView;
    }

    void save() {
        if (!dirty) return;
        dirty = false;
        Map<UUID, String> snapshot = new HashMap<>(owners);
        files.write(files.members(), out -> {
            out.writeInt(snapshot.size());
            for (Map.Entry<UUID, String> entry : snapshot.entrySet()) {
                out.writeLong(entry.getKey().getMostSignificantBits());
                out.writeLong(entry.getKey().getLeastSignificantBits());
                out.writeUTF(entry.getValue());
            }
        });
    }

    private static Map<UUID, String> readOwners(DataInputStream in, int version) throws IOException {
        int count = in.readInt();
        Map<UUID, String> stored = new HashMap<>();
        for (int i = 0; i < count; i++) stored.put(new UUID(in.readLong(), in.readLong()), in.readUTF());
        return stored;
    }
}
