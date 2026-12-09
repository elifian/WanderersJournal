package dev.elifian.journal.common.catalog;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.network.NetworkProtocol;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
//#if MC >= 26.3
//$$ import net.minecraft.util.Prediction;
//#endif

/**
 * Server side steps shared by the bestiary and the finds: entry sync, photo attach and detach, forgetting.
 */
public final class CatalogSync {

    private static final int ENTRIES_PER_PACKET = 16;

    private CatalogSync() {
    }

    /**
     * Sends the entries in chunks; the first packet replaces the client copy, so an empty catalog still clears it.
     */
    public static <E> void sendEntries(ServerPlayer player, Collection<E> catalog, BiFunction<Boolean, List<E>, CustomPacketPayload> packet) {
        List<E> entries = new ArrayList<>(catalog);
        NetworkProtocol.send(player, packet.apply(true, entries.subList(0, Math.min(ENTRIES_PER_PACKET, entries.size()))));
        for (int start = ENTRIES_PER_PACKET; start < entries.size(); start += ENTRIES_PER_PACKET) {
            NetworkProtocol.send(player, packet.apply(false, entries.subList(start, Math.min(start + ENTRIES_PER_PACKET, entries.size()))));
        }
    }

    /**
     * Moves the photo shown at {@code slot} and {@code index} onto an entry when {@code depicts} accepts it; the photo {@code store} displaces goes back to the player.
     * Server thread only.
     *
     * @return the photo now attached, or {@link ItemStack#EMPTY} when the carried photo does not depict the entry
     */
    public static ItemStack attach(ServerPlayer player, int slot, int index, Predicate<ItemStack> depicts, UnaryOperator<ItemStack> store) {
        Inventory inventory = player.getInventory();
        ItemStack shown = JournalApi.carriedPhoto(inventory, slot, index);
        if (shown.isEmpty() || !depicts.test(shown)) return ItemStack.EMPTY;
        ItemStack photo = JournalApi.takePhoto(inventory, slot, index);
        giveBack(player, store.apply(photo));
        return photo;
    }

    /**
     * Puts a detached photo into the inventory, or drops it when the inventory is full.
     *
     * @return false when {@code photo} is empty and nothing was returned
     */
    public static boolean giveBack(ServerPlayer player, ItemStack photo) {
        if (photo.isEmpty()) return false;
//#if MC >= 26.3
        //$$ player.getInventory().placeItemBackInInventory(photo, Prediction.SERVER_ONLY);
//#else
        player.getInventory().placeItemBackInInventory(photo);
//#endif
        return true;
    }

    /**
     * Forgets each entry {@code forget} accepts, returns its detached photo to the player and resends the progress when anything changed.
     *
     * @return how many entries were forgotten
     */
    public static int forget(ServerPlayer player, Collection<ResourceLocation> ids, Predicate<ResourceLocation> forget, Function<ResourceLocation, ItemStack> detach, Consumer<ServerPlayer> sendProgress) {
        int forgotten = 0;
        for (ResourceLocation id : ids) {
            if (!forget.test(id)) continue;
            giveBack(player, detach.apply(id));
            forgotten++;
        }
        if (forgotten > 0) sendProgress.accept(player);
        return forgotten;
    }
}
