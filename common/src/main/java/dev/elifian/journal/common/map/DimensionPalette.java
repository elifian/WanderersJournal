package dev.elifian.journal.common.map;

import dev.elifian.journal.common.WanderersJournal;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class DimensionPalette {

    public static final ResourceLocation UNKNOWN = WanderersJournal.id("unknown");

    private final List<ResourceLocation> ids = new ArrayList<>();
    private final Object2IntOpenHashMap<ResourceLocation> indices = new Object2IntOpenHashMap<>();
    private boolean dirty;

    public DimensionPalette() {
        add(UNKNOWN);
    }

    public void load(List<ResourceLocation> stored) {
        ids.clear();
        indices.clear();
        add(UNKNOWN);
        for (ResourceLocation id : stored) if (!indices.containsKey(id)) add(id);
    }

    public short indexOf(ResourceLocation tile) {
        int index = indices.getOrDefault(tile, -1);
        if (index >= 0) return (short) index;
        if (ids.size() >= Short.MAX_VALUE) throw new IllegalStateException("Tile palette is full");
        dirty = true;
        return (short) add(tile);
    }

    public int size() {
        return ids.size();
    }

    public List<ResourceLocation> ids() {
        return ids;
    }

    public boolean takeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    public static void writeIds(DataOutputStream out, List<ResourceLocation> ids) throws IOException {
        out.writeInt(ids.size());
        for (ResourceLocation id : ids) out.writeUTF(id.toString());
    }

    public static List<ResourceLocation> readIds(DataInputStream in) throws IOException {
        int count = in.readInt();
        List<ResourceLocation> ids = new ArrayList<>(count);
        for (int i = 0; i < count; i++) ids.add(ResourceLocation.parse(in.readUTF()));
        return ids;
    }

    private int add(ResourceLocation id) {
        int index = ids.size();
        ids.add(id);
        indices.put(id, index);
        return index;
    }
}
