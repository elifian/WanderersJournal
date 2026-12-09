package dev.elifian.journal.common.client.find;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.client.catalog.ClientCatalog;
import dev.elifian.journal.common.find.FindEntry;
import dev.elifian.journal.common.find.FindService;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.c2s.FindAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.FindDetachC2SPacket;
import dev.elifian.journal.common.network.s2c.FindDataS2CPacket;
import dev.elifian.journal.common.network.s2c.FindProgressS2CPacket;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public final class ClientFinds {

    public static final ClientCatalog<FindEntry, ResourceLocation> CATALOG = new ClientCatalog<>(JournalModule.FINDS, WanderersJournal.text("discovery.finds"), FindEntry::id, FindService::name, entry -> List.of(entry.kind()),
            (first, second) -> 0);

    private ClientFinds() {
    }

    public static void accept(FindDataS2CPacket data) {
        CATALOG.acceptEntries(data.replace(), data.entries());
    }

    public static void accept(FindProgressS2CPacket data) {
        CATALOG.acceptProgress(data.replace(), data.found(), data.photos(), data.detached());
    }

    public static void clear() {
        CATALOG.clear();
    }

    public static void attach(int slot, int index, ResourceLocation find) {
        ServerJournal.send(new FindAttachC2SPacket(slot, index, find));
    }

    public static void detach(ResourceLocation find) {
        ServerJournal.send(new FindDetachC2SPacket(find));
    }

    public static List<FindEntry.Placed> picture(FindEntry entry) {
        if (!entry.picture().isEmpty() || entry.blocks().isEmpty() || entry.blocks().getFirst().tag()) {
            return entry.picture();
        }
        return BuiltInRegistries.BLOCK.getOptional(entry.blocks().getFirst().id()).map(block -> List.of(new FindEntry.Placed(BlockPos.ZERO, block.defaultBlockState()))).orElse(List.of());
    }
}
