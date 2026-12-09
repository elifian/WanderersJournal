package dev.elifian.journal.common.api;

import com.mojang.serialization.Codec;
import dev.elifian.journal.common.data.JournalDataSync;
import java.util.Optional;
import java.util.function.UnaryOperator;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Data an addon keeps in the journal, registered with {@link JournalApi#registerJournalData}. Every owner holds one immutable value: the player, or with server
 * {@code map.knowledge} set to {@code journal} the journal book the player holds, so whoever holds that book reads and edits the same value, and another book
 * or no book shows another value or none. The server saves values with the world, keeps the values of ids no mod registers untouched, and sends each player
 * the value of their owner whenever the owner changes and after every {@link #update}.
 *
 * @param <T> the value type; {@link #update} replaces it whole, so it must not be changed in place
 */
public final class JournalData<T> {

    private final ResourceLocation id;
    private final Codec<T> codec;
    private final StreamCodec<RegistryFriendlyByteBuf, T> streamCodec;
    private final T empty;
    private Optional<T> client = Optional.empty();
    private int revision;

    JournalData(ResourceLocation id, Codec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec, T empty) {
        this.id = id;
        this.codec = codec;
        this.streamCodec = streamCodec;
        this.empty = empty;
    }

    /** The id the values are saved and sent under. */
    public ResourceLocation id() {
        return id;
    }

    /** Saves a value with the world; a damaged saved value keeps what this codec can still read, and one it cannot read at all stays saved untouched while {@link #get} reports nothing and {@link #update} refuses. */
    public Codec<T> codec() {
        return codec;
    }

    /** Sends a value to the client. */
    public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
        return streamCodec;
    }

    /** The value of an owner that has nothing saved yet. */
    public T empty() {
        return empty;
    }

    /** The value of the player's owner, decoded from the save on each call; empty with {@code journal} knowledge while the player holds no journal book, and when the saved value cannot be read at all. Server thread only. */
    public Optional<T> get(ServerPlayer player) {
        return JournalDataSync.get(player, this);
    }

    /** Replaces the value of the player's owner with {@code change} applied to it, saves it and sends it to every online player of that owner; false when the player has no owner or the saved value cannot be read at all. Server thread only. */
    public boolean update(ServerPlayer player, UnaryOperator<T> change) {
        return JournalDataSync.update(player, this, change);
    }

    /** The value of the local player's owner as last sent by the server; empty before it arrives, without the mod on the server and while no journal book is held with {@code journal} knowledge. Client thread only. */
    public Optional<T> client() {
        return client;
    }

    /** Grows by one each time {@link #client} changes, so a screen can rebuild what it shows only then. Client thread only. */
    public int revision() {
        return revision;
    }

    /** Takes a value sent by the server, or empty when the player has no owner or leaves; the journal calls it, addons do not. Client thread only. */
    public void receive(Optional<T> value) {
        client = value;
        revision++;
    }
}
