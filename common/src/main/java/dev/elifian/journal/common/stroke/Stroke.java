package dev.elifian.journal.common.stroke;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.network.DimensionCodec;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public record Stroke(UUID id, UUID owner, Visibility visibility, ResourceKey<Level> dim, int rgb, int width, ResourceLocation style, int[] x, int[] z, Optional<UUID> journal) {

    public static final int MIN_WIDTH = 1;
    public static final int MAX_WIDTH = 3;
    public static final int MAX_POINTS = 4096;
    public static final int MAX_LENGTH_BLOCKS = 16384;

    private static final Codec<int[]> POINTS_CODEC = Codec.INT_STREAM.xmap(IntStream::toArray, Arrays::stream);
    private static final double SIMPLIFY_BLOCKS = 1.0;

    public static final Codec<Stroke> CODEC = RecordCodecBuilder.<Stroke>create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Stroke::id),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Stroke::owner),
            Visibility.CODEC.optionalFieldOf("visibility", Visibility.TEAM).forGetter(Stroke::visibility),
            Level.RESOURCE_KEY_CODEC.fieldOf("dim").forGetter(Stroke::dim),
            Codec.INT.fieldOf("rgb").forGetter(Stroke::rgb),
            Codec.intRange(MIN_WIDTH, MAX_WIDTH).optionalFieldOf("width", MIN_WIDTH).forGetter(Stroke::width),
            StrokeStyle.ID_CODEC.optionalFieldOf("style", StrokeStyle.SOLID.id()).forGetter(Stroke::style),
            POINTS_CODEC.fieldOf("x").forGetter(Stroke::x),
            POINTS_CODEC.fieldOf("z").forGetter(Stroke::z),
            UUIDUtil.CODEC.optionalFieldOf("journal").forGetter(Stroke::journal)
    ).apply(instance, Stroke::new)).validate(Stroke::validate);

    public static final StreamCodec<ByteBuf, Stroke> STREAM_CODEC = StreamCodec.of(Stroke::write, Stroke::read);


    private static DataResult<Stroke> validate(Stroke stroke) {
        if (stroke.x.length != stroke.z.length || stroke.x.length == 0 || stroke.x.length > MAX_POINTS) {
            return DataResult.error(() -> "Stroke " + stroke.id + " has " + stroke.x.length + " x and " + stroke.z.length + " z coordinates");
        }
        return DataResult.success(stroke);
    }

    private static void write(ByteBuf buffer, Stroke stroke) {
        UUIDUtil.STREAM_CODEC.encode(buffer, stroke.id);
        UUIDUtil.STREAM_CODEC.encode(buffer, stroke.owner);
        Visibility.STREAM_CODEC.encode(buffer, stroke.visibility);
        DimensionCodec.STREAM_CODEC.encode(buffer, stroke.dim);
        ByteBufCodecs.INT.encode(buffer, stroke.rgb);
        ByteBufCodecs.VAR_INT.encode(buffer, stroke.width);
        ResourceLocation.STREAM_CODEC.encode(buffer, stroke.style);
        ByteBufCodecs.VAR_INT.encode(buffer, stroke.x.length);
        int previousX = 0;
        int previousZ = 0;
        for (int i = 0; i < stroke.x.length; i++) {
            ByteBufCodecs.VAR_INT.encode(buffer, zigzag(stroke.x[i] - previousX));
            ByteBufCodecs.VAR_INT.encode(buffer, zigzag(stroke.z[i] - previousZ));
            previousX = stroke.x[i];
            previousZ = stroke.z[i];
        }
    }

    private static Stroke read(ByteBuf buffer) {
        UUID id = UUIDUtil.STREAM_CODEC.decode(buffer);
        UUID owner = UUIDUtil.STREAM_CODEC.decode(buffer);
        Visibility visibility = Visibility.STREAM_CODEC.decode(buffer);
        ResourceKey<Level> dim = DimensionCodec.STREAM_CODEC.decode(buffer);
        int rgb = ByteBufCodecs.INT.decode(buffer);
        int width = ByteBufCodecs.VAR_INT.decode(buffer);
        ResourceLocation style = ResourceLocation.STREAM_CODEC.decode(buffer);
        int count = ByteBufCodecs.VAR_INT.decode(buffer);
        if (count < 1 || count > MAX_POINTS) throw new DecoderException("Stroke with " + count + " points");
        int[] x = new int[count];
        int[] z = new int[count];
        int previousX = 0;
        int previousZ = 0;
        for (int i = 0; i < count; i++) {
            previousX = x[i] = previousX + unzigzag(ByteBufCodecs.VAR_INT.decode(buffer));
            previousZ = z[i] = previousZ + unzigzag(ByteBufCodecs.VAR_INT.decode(buffer));
        }
        return new Stroke(id, owner, visibility, dim, rgb, width, style, x, z, Optional.empty());
    }

    private static int zigzag(int value) {
        return value << 1 ^ value >> 31;
    }

    private static int unzigzag(int value) {
        return value >>> 1 ^ -(value & 1);
    }

    public int points() {
        return x.length;
    }

    public double length() {
        double length = 0.0;
        for (int i = 1; i < x.length; i++) length += Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
        return length;
    }

    public Stroke with(int rgb, int width, ResourceLocation style, Visibility visibility) {
        return new Stroke(id, owner, visibility, dim, rgb, width, style, x, z, journal);
    }

    public Stroke ownedBy(UUID player) {
        return new Stroke(id, player, visibility, dim, rgb, width, style, x, z, journal);
    }

    public Stroke filed(Optional<UUID> book) {
        return journal.isPresent() || book.isEmpty() ? this : new Stroke(id, owner, visibility, dim, rgb, width, style, x, z, book);
    }

    /** The stroke stored for a new drawing request, simplified and owned by {@code author}; null for an invalid look or path. */
    public @Nullable Stroke accepted(UUID author) {
        return validLook() && validPath() ? ownedBy(author).simplified() : null;
    }

    /** {@code existing} with the look of this edit request; null for an invalid look. */
    public @Nullable Stroke restyled(Stroke existing) {
        return validLook() ? existing.with(rgb, width, style, visibility) : null;
    }

    private boolean validLook() {
        return (rgb & ~0xFFFFFF) == 0 && width >= MIN_WIDTH && width <= MAX_WIDTH;
    }

    private boolean validPath() {
        if (x.length < 2) return false;
        for (int i = 0; i < x.length; i++) {
            if (Math.abs(x[i]) > Level.MAX_LEVEL_SIZE || Math.abs(z[i]) > Level.MAX_LEVEL_SIZE) return false;
        }
        return length() <= MAX_LENGTH_BLOCKS;
    }

    public Stroke simplified() {
        int count = x.length;
        if (count <= 2) return this;
        boolean[] kept = new boolean[count];
        kept[0] = true;
        kept[count - 1] = true;
        int[] spans = new int[count * 2];
        int top = 0;
        spans[top++] = 0;
        spans[top++] = count - 1;
        int keptCount = 2;
        while (top > 0) {
            int last = spans[--top];
            int first = spans[--top];
            int farthest = -1;
            double farthestDistance = SIMPLIFY_BLOCKS;
            for (int i = first + 1; i < last; i++) {
                double distance = distanceToSegment(x[i], z[i], x[first], z[first], x[last], z[last]);
                if (distance <= farthestDistance) continue;
                farthest = i;
                farthestDistance = distance;
            }
            if (farthest < 0) continue;
            kept[farthest] = true;
            keptCount++;
            spans[top++] = first;
            spans[top++] = farthest;
            spans[top++] = farthest;
            spans[top++] = last;
        }
        if (keptCount == count) return this;
        int[] keptX = new int[keptCount];
        int[] keptZ = new int[keptCount];
        int next = 0;
        for (int i = 0; i < count; i++) {
            if (!kept[i]) continue;
            keptX[next] = x[i];
            keptZ[next++] = z[i];
        }
        return new Stroke(id, owner, visibility, dim, rgb, width, style, keptX, keptZ, journal);
    }

    public static double distanceToSegment(double pointX, double pointZ, double startX, double startZ, double endX, double endZ) {
        double segmentX = endX - startX;
        double segmentZ = endZ - startZ;
        double offsetX = pointX - startX;
        double offsetZ = pointZ - startZ;
        double squared = segmentX * segmentX + segmentZ * segmentZ;
        double along = squared == 0.0 ? 0.0 : Math.clamp((offsetX * segmentX + offsetZ * segmentZ) / squared, 0.0, 1.0);
        return Math.hypot(offsetX - along * segmentX, offsetZ - along * segmentZ);
    }
}
