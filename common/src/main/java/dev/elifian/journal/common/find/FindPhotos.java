package dev.elifian.journal.common.find;

import dev.elifian.journal.common.api.PhotoView;
import dev.elifian.journal.common.api.Sight;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FindPhotos {

    static final double RANGE = 64.0;
    private static final int RAYS = 12;

    private FindPhotos() {
    }

    public static boolean depicts(FindEntry entry, PhotoView view, @Nullable Level level, RegistryAccess registries) {
        return !depicted(List.of(entry), view, level, registries).isEmpty();
    }

    public static List<FindEntry> depicted(List<FindEntry> entries, PhotoView view, @Nullable Level level, RegistryAccess registries) {
        Level here = level != null && level.dimension().location().equals(view.dimension()) ? level : null;
        BlockPos camera = BlockPos.containing(view.position());
        Sight around = Sight.photographed(view, camera, here, registries);
        Set<FindEntry> seen = new HashSet<>();
        List<FindEntry> blocks = new ArrayList<>();
        for (FindEntry entry : entries) {
            if ((entry.place() || inStructure(entry, view) || inFrame(entry, view)) && entry.allows(around)) {
                seen.add(entry);
            } else if (!entry.blocks().isEmpty()) {
                blocks.add(entry);
            }
        }
        if (!blocks.isEmpty() && here != null && here.isLoaded(camera)) {
            trace(blocks, view, here, seen, pos -> Sight.photographed(view, pos, here, registries));
        }
        return entries.stream().filter(seen::contains).toList();
    }

    private static boolean inStructure(FindEntry entry, PhotoView view) {
        for (ResourceLocation structure : entry.structures()) if (view.structures().contains(structure)) return true;
        return false;
    }

    private static boolean inFrame(FindEntry entry, PhotoView view) {
        if (entry.entities().isEmpty()) return false;
        for (ResourceLocation entity : view.entities()) {
            if (BuiltInRegistries.ENTITY_TYPE.getOptional(entity).filter(entry::matches).isPresent()) return true;
        }
        return false;
    }

    private static void trace(List<FindEntry> blocks, PhotoView view, Level level, Set<FindEntry> seen, Function<BlockPos, Sight> sight) {
        Vec3 forward = Vec3.directionFromRotation(view.pitch(), view.yaw());
        Vec3 up = Vec3.directionFromRotation(view.pitch() - 90.0f, view.yaw());
        Vec3 right = forward.cross(up);
        double spread = Math.tan(Math.toRadians(view.fov() / 2.0));
        for (int row = -RAYS; row <= RAYS; row++) {
            for (int column = -RAYS; column <= RAYS; column++) {
                ray(level, view.position(), forward.add(up.scale(spread * row / RAYS)).add(right.scale(spread * column / RAYS)).normalize(), blocks, seen, sight);
            }
        }
    }

    public static @Nullable BlockPos ray(Level level, Vec3 from, Vec3 direction, List<FindEntry> blocks, Set<FindEntry> seen, Function<BlockPos, Sight> sight) {
        return BlockGetter.traverseBlocks(from, from.add(direction.scale(RANGE)), level, (getter, pos) -> visit(getter, pos, blocks, seen, sight),
                getter -> null);
    }

    private static @Nullable BlockPos visit(BlockGetter getter, BlockPos pos, List<FindEntry> blocks, Set<FindEntry> seen, Function<BlockPos, Sight> sight) {
        BlockState state = getter.getBlockState(pos);
        for (FindEntry entry : blocks) {
            if (!seen.contains(entry) && entry.matches(state) && entry.allows(sight.apply(pos.immutable()))) {
                seen.add(entry);
            }
        }
        return state.getCollisionShape(getter, pos).isEmpty() ? null : pos.immutable();
    }
}
