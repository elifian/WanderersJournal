package dev.elifian.journal.common.album;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.JournalData;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record Album(List<AlbumEntry> entries) {

    public static final Album EMPTY = new Album(List.of());
    public static final Codec<Album> CODEC = RecordCodecBuilder.create(instance -> instance.group(AlbumEntry.CODEC.listOf().optionalFieldOf("entries", List.of()).forGetter(Album::entries)).apply(instance, Album::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Album> STREAM_CODEC = AlbumEntry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(Album::new, Album::entries);

    private static JournalData<Album> data;

    public static void register() {
        data = JournalApi.registerJournalData(WanderersJournal.id("album"), CODEC, STREAM_CODEC, EMPTY);
    }

    public static JournalData<Album> data() {
        return data;
    }

    public Optional<AlbumEntry> entry(UUID id) {
        return entries.stream().filter(entry -> entry.id().equals(id)).findFirst();
    }

    public Album with(AlbumEntry changed) {
        List<AlbumEntry> next = new ArrayList<>(entries);
        for (int i = 0; i < next.size(); i++) {
            if (!next.get(i).id().equals(changed.id())) continue;
            next.set(i, changed);
            return new Album(List.copyOf(next));
        }
        next.add(changed);
        return new Album(List.copyOf(next));
    }

    public Album without(UUID id) {
        return new Album(entries.stream().filter(entry -> !entry.id().equals(id)).toList());
    }
}
