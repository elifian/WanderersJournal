package dev.elifian.journal.common.map;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.item.JournalItems;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.data.MovedSavedData;
//$$ import net.minecraft.world.level.saveddata.SavedDataType;
//#endif

final class JournalBooks extends SavedData {

    private static final String NAME = "wanderers_journal_books";
    private static final String OPENED = "opened";
    private static final String SEEDED = "seeded";
    private static final Codec<Map<UUID, UUID>> OPENED_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, UUIDUtil.CODEC);
    private static final Codec<List<UUID>> SEEDED_CODEC = UUIDUtil.CODEC.listOf();
//#if MC < 26.1
    private static final Factory<JournalBooks> FACTORY = new Factory<>(JournalBooks::new, JournalBooks::load, null);
//#endif

    private final Map<UUID, UUID> opened = new HashMap<>();
    private final Set<UUID> seeded = new HashSet<>();

    static JournalBooks get(MinecraftServer server) {
//#if MC >= 26.1
        //$$ return MovedSavedData.computeIfAbsent(server.overworld(), type(server.registryAccess()), NAME);
//#else
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
//#endif
    }

    private static JournalBooks load(CompoundTag tag, HolderLookup.Provider registries) {
        JournalBooks books = new JournalBooks();
        if (tag.contains(OPENED)) OPENED_CODEC.parse(NbtOps.INSTANCE, tag.get(OPENED)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(books.opened::putAll);
        if (tag.contains(SEEDED)) SEEDED_CODEC.parse(NbtOps.INSTANCE, tag.get(SEEDED)).resultOrPartial(WanderersJournal.LOGGER::error).ifPresent(books.seeded::addAll);
        return books;
    }

    @Nullable UUID held(Player player) {
        UUID last = opened.get(player.getUUID());
        Inventory inventory = player.getInventory();
        UUID first = null;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            UUID book = JournalItems.isJournal(stack) ? JournalItems.journalId(stack) : null;
            if (book == null) continue;
            if (book.equals(last)) return book;
            if (first == null) first = book;
        }
        return first;
    }

    void open(UUID player, UUID book) {
        if (!book.equals(opened.put(player, book))) setDirty();
    }

    boolean seed(UUID player) {
        if (!seeded.add(player)) return false;
        setDirty();
        return true;
    }

//#if MC < 26.1
    @Override
//#endif
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(OPENED, OPENED_CODEC.encodeStart(NbtOps.INSTANCE, opened).getOrThrow());
        tag.put(SEEDED, SEEDED_CODEC.encodeStart(NbtOps.INSTANCE, List.copyOf(seeded)).getOrThrow());
        return tag;
    }

//#if MC >= 26.1
    //$$ private static SavedDataType<JournalBooks> type(HolderLookup.Provider registries) {
        //$$ return new SavedDataType<>(WanderersJournal.id(NAME), JournalBooks::new, CompoundTag.CODEC.xmap(tag -> load(tag, registries), storage -> storage.save(new CompoundTag(), registries)), null);
    //$$ }
//#endif
}
