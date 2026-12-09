package dev.elifian.journal.common.client.stroke;

import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.item.ink.JournalInk;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.network.c2s.StrokeRequestC2SPacket;
import dev.elifian.journal.common.network.s2c.StrokeSyncS2CPacket;
import dev.elifian.journal.common.stroke.Stroke;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.server.permissions.Permission;
//$$ import net.minecraft.server.permissions.Permissions;
//#endif

public final class ClientStrokes {

//#if MC >= 26.1
    //$$ private static final Permission OPERATOR_LEVEL = Permissions.COMMANDS_GAMEMASTER;
//#else
    private static final int OPERATOR_LEVEL = 2;
//#endif
    private static final Map<UUID, Drawn> STROKES = new LinkedHashMap<>();

    private ClientStrokes() {
    }

    public static void accept(StrokeSyncS2CPacket sync) {
        if (sync.full()) STROKES.clear();
        JournalInk.setFree(sync.freeInk());
        for (UUID id : sync.removed()) STROKES.remove(id);
        for (Stroke stroke : sync.upserts()) STROKES.put(stroke.id(), Drawn.of(stroke));
    }

    public static void clear() {
        STROKES.clear();
        ClientStrokeStyles.clear();
        Pen.reset();
    }

    public static Collection<Drawn> all() {
        return STROKES.values();
    }

    public static boolean has(UUID id) {
        return STROKES.containsKey(id);
    }

    public static @Nullable Stroke lastOwn(ResourceKey<Level> dimension) {
        UUID player = Minecraft.getInstance().player.getUUID();
        Stroke last = null;
        for (Drawn drawn : STROKES.values()) {
            if (drawn.stroke().owner().equals(player) && drawn.stroke().dim().equals(dimension)) last = drawn.stroke();
        }
        return last;
    }

    public static boolean own(Stroke stroke) {
        return stroke.owner().equals(Minecraft.getInstance().player.getUUID());
    }

    public static boolean editable(Stroke stroke) {
        LocalPlayer player = Minecraft.getInstance().player;
        return stroke.owner().equals(player.getUUID()) || stroke.visibility() == Visibility.PRIVATE || player.hasPermissions(OPERATOR_LEVEL);
    }

    public static void save(Stroke stroke) {
        ServerJournal.send(new StrokeRequestC2SPacket(stroke, false));
    }

    public static void delete(Stroke stroke) {
        ServerJournal.send(new StrokeRequestC2SPacket(stroke, true));
    }

    public record Drawn(Stroke stroke, int minX, int minZ, int maxX, int maxZ) {

        static Drawn of(Stroke stroke) {
            int minX = Integer.MAX_VALUE;
            int minZ = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int maxZ = Integer.MIN_VALUE;
            for (int i = 0; i < stroke.points(); i++) {
                minX = Math.min(minX, stroke.x()[i]);
                minZ = Math.min(minZ, stroke.z()[i]);
                maxX = Math.max(maxX, stroke.x()[i]);
                maxZ = Math.max(maxZ, stroke.z()[i]);
            }
            return new Drawn(stroke, minX, minZ, maxX, maxZ);
        }
    }
}
