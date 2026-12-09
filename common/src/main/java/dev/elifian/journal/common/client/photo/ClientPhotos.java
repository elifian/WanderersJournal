package dev.elifian.journal.common.client.photo;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.PhotoSource;
import dev.elifian.journal.common.api.PhotoView;
import dev.elifian.journal.common.client.ServerJournal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class ClientPhotos {

    private ClientPhotos() {
    }

    public record InventoryPhoto(int slot, int index, ItemStack stack, List<EntityType<?>> depicted, Optional<PhotoView> view) {
    }

    public static boolean available() {
        return ServerJournal.present() && !JournalApi.photoSources().isEmpty();
    }

    public static List<InventoryPhoto> carried(Player player) {
        List<InventoryPhoto> photos = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            List<ItemStack> held = JournalApi.carriedPhotos(stack);
            for (int index = 0; index < held.size(); index++) {
                ItemStack photo = held.get(index);
                Optional<PhotoSource> source = JournalApi.photoSource(photo);
                if (source.isPresent()) {
                    photos.add(new InventoryPhoto(slot, index, photo, source.get().depicted(photo), source.get().view(photo)));
                }
            }
        }
        return photos;
    }
}
