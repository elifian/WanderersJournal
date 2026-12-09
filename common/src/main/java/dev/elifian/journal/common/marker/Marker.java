package dev.elifian.journal.common.marker;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.marker.block.BlockMarkers;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.locale.Language;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public record Marker(UUID id, ResourceLocation type, String label, ResourceKey<Level> dim, int x, int z, UUID owner, Visibility visibility, boolean automatic, String tag, int size, int angle, boolean spaced, Optional<Integer> color, String description, Optional<UUID> journal) {

    public static final int MAX_LABEL = 48;
    public static final int MAX_DESCRIPTION = 256;
    public static final int MAX_TAG = 32;
    public static final UUID SERVER_OWNER = new UUID(0L, 0L);
    public static final String DEATH_TAG = WanderersJournal.id("death").toString();
    public static final int SIZES = 3;
    public static final int DEFAULT_SIZE = 1;
    public static final int ANGLES = 24;
    public static final int ANGLE_STEP_DEGREES = 15;
    public static final String TRANSLATION_PREFIX = "\u00a7";

    public static final Codec<Marker> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Marker::id),
            ResourceLocation.CODEC.fieldOf("type").forGetter(Marker::type),
            Codec.STRING.optionalFieldOf("label", "").forGetter(Marker::label),
            Level.RESOURCE_KEY_CODEC.fieldOf("dim").forGetter(Marker::dim),
            Codec.INT.fieldOf("x").forGetter(Marker::x),
            Codec.INT.fieldOf("z").forGetter(Marker::z),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Marker::owner),
            Visibility.CODEC.optionalFieldOf("visibility", Visibility.TEAM).forGetter(Marker::visibility),
            Codec.BOOL.optionalFieldOf("automatic", false).forGetter(Marker::automatic),
            Codec.string(0, MAX_TAG).optionalFieldOf("tag", "").forGetter(Marker::tag),
            Codec.intRange(0, SIZES - 1).lenientOptionalFieldOf("size", DEFAULT_SIZE).forGetter(Marker::size),
            Codec.intRange(0, ANGLES - 1).lenientOptionalFieldOf("angle", 0).forGetter(Marker::angle),
            Codec.BOOL.optionalFieldOf("spaced", false).forGetter(Marker::spaced),
            Codec.intRange(0, 0xFFFFFF).lenientOptionalFieldOf("color").forGetter(Marker::color),
            Codec.STRING.optionalFieldOf("description", "").forGetter(Marker::description),
            UUIDUtil.CODEC.optionalFieldOf("journal").forGetter(Marker::journal)
    ).apply(instance, Marker::new));

    public static final StreamCodec<ByteBuf, Marker> STREAM_CODEC = StreamCodec.of(Marker::write, Marker::read);

    private static final StreamCodec<ByteBuf, String> LABEL_CODEC = ByteBufCodecs.stringUtf8(MAX_LABEL);
    private static final StreamCodec<ByteBuf, String> TAG_CODEC = ByteBufCodecs.stringUtf8(MAX_TAG);
    private static final StreamCodec<ByteBuf, Optional<Integer>> COLOR_CODEC = ByteBufCodecs.optional(ByteBufCodecs.INT);
    private static final StreamCodec<ByteBuf, String> DESCRIPTION_CODEC = ByteBufCodecs.stringUtf8(MAX_DESCRIPTION);
    private static final int UNCOLORED_INK = JournalPalette.INK & 0xFFFFFF;

    public Marker(UUID id, ResourceLocation type, String label, ResourceKey<Level> dim, int x, int z, UUID owner, Visibility visibility, boolean automatic, String tag) {
        this(id, type, label, dim, x, z, owner, visibility, automatic, tag, DEFAULT_SIZE, 0, false, Optional.empty(), "", Optional.empty());
    }

    public static String fitLabel(String label) {
        return StringUtil.truncateStringIfNecessary(label, MAX_LABEL, false);
    }

    /** The marker stored for a client request: text and shape normalized, place and owner kept from {@code existing}; null for an out-of-range colour. */
    public @Nullable Marker sanitized(@Nullable Marker existing, UUID author) {
        if (color.filter(rgb -> (rgb & ~0xFFFFFF) != 0).isPresent()) return null;
        String cleanLabel = fitLabel(StringUtil.filterText(label));
        int cleanSize = Math.clamp(size, 0, SIZES - 1);
        int cleanAngle = Math.floorMod(angle, ANGLES);
        String cleanDescription = fitDescription(description);
        if (existing != null) {
            return existing.with(type, label.equals(existing.label) ? existing.label : cleanLabel, visibility, cleanSize, cleanAngle, spaced, color, cleanDescription);
        }
        return new Marker(id, type, cleanLabel, dim, x, z, author, visibility, false, "", cleanSize, cleanAngle, spaced, color, cleanDescription, Optional.empty());
    }

    public static String fitDescription(String description) {
        return StringUtil.truncateStringIfNecessary(StringUtil.filterText(description, true).strip(), MAX_DESCRIPTION, false);
    }

    public static String translatedLabel(String key, String fallback) {
        String label = TRANSLATION_PREFIX + key;
        return label.length() <= MAX_LABEL ? label : fitLabel(fallback);
    }

    public String shownLabel() {
        return label.startsWith(TRANSLATION_PREFIX) ? Language.getInstance().getOrDefault(label.substring(TRANSLATION_PREFIX.length())) : label;
    }

    public int inkRgb() {
        return color.orElse(UNCOLORED_INK);
    }

    public JournalModule module() {
        if (tag.equals(DEATH_TAG)) return JournalModule.GRAVES;
        return tag.startsWith(BlockMarkers.TAG_PREFIX) ? JournalModule.BLOCK_MARKERS : JournalModule.MARKERS;
    }

    private static void write(ByteBuf buffer, Marker marker) {
        UUIDUtil.STREAM_CODEC.encode(buffer, marker.id);
        ResourceLocation.STREAM_CODEC.encode(buffer, marker.type);
        LABEL_CODEC.encode(buffer, marker.label);
        DimensionCodec.STREAM_CODEC.encode(buffer, marker.dim);
        ByteBufCodecs.VAR_INT.encode(buffer, marker.x);
        ByteBufCodecs.VAR_INT.encode(buffer, marker.z);
        UUIDUtil.STREAM_CODEC.encode(buffer, marker.owner);
        Visibility.STREAM_CODEC.encode(buffer, marker.visibility);
        ByteBufCodecs.BOOL.encode(buffer, marker.automatic);
        TAG_CODEC.encode(buffer, marker.tag);
        ByteBufCodecs.VAR_INT.encode(buffer, marker.size);
        ByteBufCodecs.VAR_INT.encode(buffer, marker.angle);
        ByteBufCodecs.BOOL.encode(buffer, marker.spaced);
        COLOR_CODEC.encode(buffer, marker.color);
        DESCRIPTION_CODEC.encode(buffer, marker.description);
    }

    private static Marker read(ByteBuf buffer) {
        UUID id = UUIDUtil.STREAM_CODEC.decode(buffer);
        ResourceLocation type = ResourceLocation.STREAM_CODEC.decode(buffer);
        String label = LABEL_CODEC.decode(buffer);
        ResourceKey<Level> dim = DimensionCodec.STREAM_CODEC.decode(buffer);
        int x = ByteBufCodecs.VAR_INT.decode(buffer);
        int z = ByteBufCodecs.VAR_INT.decode(buffer);
        UUID owner = UUIDUtil.STREAM_CODEC.decode(buffer);
        Visibility visibility = Visibility.STREAM_CODEC.decode(buffer);
        boolean automatic = ByteBufCodecs.BOOL.decode(buffer);
        String tag = TAG_CODEC.decode(buffer);
        int size = ByteBufCodecs.VAR_INT.decode(buffer);
        int angle = ByteBufCodecs.VAR_INT.decode(buffer);
        boolean spaced = ByteBufCodecs.BOOL.decode(buffer);
        Optional<Integer> color = COLOR_CODEC.decode(buffer);
        String description = DESCRIPTION_CODEC.decode(buffer);
        return new Marker(id, type, label, dim, x, z, owner, visibility, automatic, tag, size, angle, spaced, color, description, Optional.empty());
    }

    public Marker with(ResourceLocation type, String label, Visibility visibility, int size, int angle, boolean spaced, Optional<Integer> color, String description) {
        return new Marker(id, type, label, dim, x, z, owner, visibility, automatic, tag, size, angle, spaced, color, description, journal);
    }

    public Marker filed(Optional<UUID> book) {
        return journal.isPresent() || book.isEmpty() ? this : new Marker(id, type, label, dim, x, z, owner, visibility, automatic, tag, size, angle, spaced, color, description, book);
    }
}
