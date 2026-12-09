package dev.elifian.journal.common.client.album;

import dev.elifian.journal.common.album.Album;
import dev.elifian.journal.common.album.AlbumSettings;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.network.c2s.AlbumAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.AlbumRemoveC2SPacket;
import dev.elifian.journal.common.network.c2s.AlbumWriteC2SPacket;
import dev.elifian.journal.common.network.s2c.AlbumLimitsS2CPacket;
import java.util.UUID;

public final class ClientAlbum {

    private static final AlbumLimitsS2CPacket DEFAULT_LIMITS = new AlbumLimitsS2CPacket(AlbumSettings.DEFAULT_ENTRIES, AlbumSettings.DEFAULT_TEXT);

    private static AlbumLimitsS2CPacket limits = DEFAULT_LIMITS;

    private ClientAlbum() {
    }

    public static void accept(AlbumLimitsS2CPacket packet) {
        limits = packet;
    }

    public static int maxEntries() {
        return limits.maxEntries();
    }

    public static int maxText() {
        return limits.maxText();
    }

    public static boolean owned() {
        return Album.data().client().isPresent();
    }

    public static Album album() {
        return Album.data().client().orElse(Album.EMPTY);
    }

    public static int revision() {
        return Album.data().revision();
    }

    public static void write(UUID entry, String text) {
        ServerJournal.send(new AlbumWriteC2SPacket(entry, text));
    }

    public static void attach(int slot, int index, UUID entry) {
        ServerJournal.send(new AlbumAttachC2SPacket(slot, index, entry));
    }

    public static void detach(UUID entry) {
        ServerJournal.send(new AlbumRemoveC2SPacket(entry, false));
    }

    public static void delete(UUID entry) {
        ServerJournal.send(new AlbumRemoveC2SPacket(entry, true));
    }

    public static void clear() {
        limits = DEFAULT_LIMITS;
    }
}
