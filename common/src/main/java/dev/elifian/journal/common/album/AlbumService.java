package dev.elifian.journal.common.album;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.catalog.CatalogSync;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.AlbumAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.AlbumRemoveC2SPacket;
import dev.elifian.journal.common.network.c2s.AlbumWriteC2SPacket;
import dev.elifian.journal.common.network.s2c.AlbumLimitsS2CPacket;
import dev.elifian.journal.common.notice.JournalNotice;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class AlbumService {

    private AlbumService() {
    }

    public static void write(ServerPlayer player, AlbumWriteC2SPacket request) {
        Optional<Album> album = Album.data().get(player);
        if (album.isEmpty()) return;
        AlbumSettings settings = AlbumSettings.current();
        String requested = request.text();
        int length = Math.min(requested.length(), settings.maxText());
        if (length < requested.length() && Character.isHighSurrogate(requested.charAt(length - 1))) length--;
        String text = requested.substring(0, length);
        Optional<AlbumEntry> entry = album.get().entry(request.entry());
        if (entry.isEmpty() && album.get().entries().size() >= settings.maxEntries()) {
            JournalNotice.send(player, JournalNotice.Kind.JOURNAL, Component.translatable("message.wanderers_journal.album_full", settings.maxEntries()));
            return;
        }
        AlbumEntry written = entry.map(found -> found.withText(text)).orElseGet(() -> new AlbumEntry(request.entry(), ItemStack.EMPTY, text));
        Album.data().update(player, current -> current.with(written));
    }

    public static void attach(ServerPlayer player, AlbumAttachC2SPacket request) {
        Optional<AlbumEntry> entry = Album.data().get(player).flatMap(album -> album.entry(request.entry()));
        if (entry.isEmpty()) return;
        CatalogSync.attach(player, request.slot(), request.index(), photo -> JournalApi.photoSource(photo).isPresent(), photo -> mount(player, entry.get(), photo));
    }

    public static void remove(ServerPlayer player, AlbumRemoveC2SPacket request) {
        Optional<AlbumEntry> entry = Album.data().get(player).flatMap(album -> album.entry(request.entry()));
        if (entry.isEmpty()) return;
        AlbumEntry removed = entry.get();
        Album.data().update(player, album -> request.whole() ? album.without(removed.id()) : album.with(removed.withPhoto(ItemStack.EMPTY)));
        CatalogSync.giveBack(player, removed.photo());
    }

    public static int forget(ServerPlayer player) {
        Optional<Album> album = Album.data().get(player);
        if (album.isEmpty() || album.get().entries().isEmpty()) return 0;
        Album.data().update(player, current -> Album.EMPTY);
        for (AlbumEntry entry : album.get().entries()) CatalogSync.giveBack(player, entry.photo());
        return album.get().entries().size();
    }

    public static void sendLimits(ServerPlayer player) {
        AlbumSettings settings = AlbumSettings.current();
        NetworkProtocol.sendIfPresent(player, new AlbumLimitsS2CPacket(settings.maxEntries(), settings.maxText()));
    }

    private static ItemStack mount(ServerPlayer player, AlbumEntry entry, ItemStack photo) {
        Album.data().update(player, album -> album.with(entry.withPhoto(photo)));
        return entry.photo();
    }
}
