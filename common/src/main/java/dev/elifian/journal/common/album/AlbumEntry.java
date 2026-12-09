package dev.elifian.journal.common.album;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public record AlbumEntry(UUID id, ItemStack photo, String text) {

    public static final int MAX_TEXT = 4096;
    public static final Codec<AlbumEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(AlbumEntry::id),
            ItemStack.OPTIONAL_CODEC.lenientOptionalFieldOf("photo", ItemStack.EMPTY).forGetter(AlbumEntry::photo),
            Codec.STRING.lenientOptionalFieldOf("text", "").forGetter(AlbumEntry::text))
            .apply(instance, AlbumEntry::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, AlbumEntry> STREAM_CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, AlbumEntry::id, ItemStack.OPTIONAL_STREAM_CODEC, AlbumEntry::photo, ByteBufCodecs.stringUtf8(MAX_TEXT), AlbumEntry::text, AlbumEntry::new);

    public AlbumEntry withPhoto(ItemStack value) {
        return new AlbumEntry(id, value, text);
    }

    public AlbumEntry withText(String value) {
        return new AlbumEntry(id, photo, value);
    }
}
