package dev.elifian.journal.common.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.entity.player.Player;

public final class InventoryChanged {

    private static final List<Consumer<Player>> LISTENERS = new ArrayList<>();

    private InventoryChanged() {
    }

    public static void listen(Consumer<Player> listener) {
        LISTENERS.add(listener);
    }

    public static void fire(Player player) {
        for (Consumer<Player> listener : LISTENERS) listener.accept(player);
    }
}
