package dev.elifian.journal.common.client.bestiary;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.BestiaryEntry;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.client.catalog.ClientCatalog;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryArt;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.c2s.BestiaryAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.BestiaryDetachC2SPacket;
import dev.elifian.journal.common.network.s2c.BestiaryDataS2CPacket;
import dev.elifian.journal.common.network.s2c.BestiaryProgressS2CPacket;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

public final class ClientBestiary {

    public static final CompoundTag NO_LOOK = new CompoundTag();
    private static final Comparator<ClientCatalog.Progress<Optional<ResourceLocation>>> OTHER_LAST_LARGEST_FIRST = Comparator.comparing((ClientCatalog.Progress<Optional<ResourceLocation>> row) -> row.chapter().isEmpty()).thenComparing(ClientCatalog.Progress::total, Comparator.reverseOrder());
    public static final ClientCatalog<BestiaryEntry, Optional<ResourceLocation>> CATALOG = new ClientCatalog<>(JournalModule.BESTIARY, WanderersJournal.text("discovery.bestiary"), BestiaryEntry::entity, entry -> BestiaryArt.name(entry.entity()), ClientBestiary::chapters, OTHER_LAST_LARGEST_FIRST);
    private static final Map<ResourceLocation, CompoundTag> LOOKS = new HashMap<>();

    private ClientBestiary() {
    }

    public static void accept(BestiaryDataS2CPacket data) {
        CATALOG.acceptEntries(data.replace(), data.entries());
    }

    public static void accept(BestiaryProgressS2CPacket progress) {
        if (progress.replace()) LOOKS.clear();
        for (BestiaryProgressS2CPacket.Look look : progress.looks()) LOOKS.put(look.entity(), look.tag());
        CATALOG.acceptProgress(progress.replace(), progress.discovered(), progress.photos(), progress.detached());
    }

    public static void clear() {
        LOOKS.clear();
        CATALOG.clear();
    }

    public static CompoundTag look(ResourceLocation entity) {
        return LOOKS.getOrDefault(entity, NO_LOOK);
    }

    public static void attach(int slot, int index, ResourceLocation entity) {
        ServerJournal.send(new BestiaryAttachC2SPacket(slot, index, entity));
    }

    public static void detach(ResourceLocation entity) {
        ServerJournal.send(new BestiaryDetachC2SPacket(entity));
    }

    public static String name(BestiaryEntry entry) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(entry.entity()).map(type -> type.getDescription().getString()).orElse(entry.entity().toString());
    }

    private static Collection<Optional<ResourceLocation>> chapters(BestiaryEntry entry) {
        if (entry.dimensions().isEmpty()) return List.of(Optional.empty());
        return entry.dimensions().stream().map(Optional::of).toList();
    }
}
