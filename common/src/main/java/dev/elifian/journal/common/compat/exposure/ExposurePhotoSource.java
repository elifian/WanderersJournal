//#file-if MC < 26.1
package dev.elifian.journal.common.compat.exposure;

import dev.elifian.journal.common.api.PhotoSource;
import dev.elifian.journal.common.api.PhotoView;
import dev.elifian.journal.common.api.Sight;
import dev.elifian.journal.common.api.Weather;
import io.github.mortuusars.exposure.util.ExtraData;
import io.github.mortuusars.exposure.util.Fov;
import io.github.mortuusars.exposure.world.camera.frame.EntityInFrame;
import io.github.mortuusars.exposure.world.camera.frame.Frame;
import io.github.mortuusars.exposure.world.item.PhotographItem;
import io.github.mortuusars.exposure.world.item.StackedPhotographsItem;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class ExposurePhotoSource implements PhotoSource {

    private static final double EYE_HEIGHT = 1.62;
    private static final int WIDEST_FOCAL_LENGTH = 18;

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.getItem() instanceof PhotographItem;
    }

    @Override
    public List<ItemStack> photographs(ItemStack stack) {
        if (stack.getItem() instanceof StackedPhotographsItem pile) return pile.getPhotographs(stack).photographs();
        return PhotoSource.super.photographs(stack);
    }

    @Override
    public ItemStack take(Inventory inventory, int slot, int index) {
        ItemStack stack = inventory.getItem(slot);
        if (!(stack.getItem() instanceof StackedPhotographsItem pile)) {
            return PhotoSource.super.take(inventory, slot, index);
        }
        ItemStack photo = pile.removePhotograph(stack, index).getItemStack();
        if (pile.getPhotographs(stack).size() == 1) {
            inventory.setItem(slot, pile.removePhotograph(stack, 0).getItemStack());
        }
        return photo;
    }

    @Override
    public List<EntityType<?>> depicted(ItemStack stack) {
        Set<EntityType<?>> types = new LinkedHashSet<>();
        for (EntityInFrame entity : frame(stack).entitiesInFrame()) {
            BuiltInRegistries.ENTITY_TYPE.getOptional(entity.id()).ifPresent(types::add);
        }
        return List.copyOf(types);
    }

    @Override
    public Optional<PhotoView> view(ItemStack stack) {
        Frame frame = frame(stack);
        ExtraData data = frame.getExtraDataForReading();
        Optional<ResourceLocation> dimension = data.get(Frame.DIMENSION);
        Optional<Vec3> position = data.get(Frame.POSITION);
        if (dimension.isEmpty() || position.isEmpty()) return Optional.empty();
        float fov = (float) Fov.focalLengthToFov(data.getOrDefault(Frame.FOCAL_LENGTH, WIDEST_FOCAL_LENGTH));
        List<ResourceLocation> entities = frame.entitiesInFrame().stream().map(EntityInFrame::id).distinct().toList();
        OptionalInt dayTime = data.get(Frame.DAY_TIME).map(time -> OptionalInt.of(Math.floorMod(time, Sight.DAY))).orElse(OptionalInt.empty());
        return Optional.of(new PhotoView(dimension.get(), position.get().add(0.0, EYE_HEIGHT, 0.0), data.getOrDefault(Frame.PITCH, 0.0f), data.getOrDefault(Frame.YAW, 0.0f), fov, data.getOrDefault(Frame.STRUCTURES, List.of()), entities, data.get(Frame.BIOME), dayTime, data.get(Frame.WEATHER).flatMap(ExposurePhotoSource::weather)));
    }

    @Override
    public void render(GuiGraphics graphics, ItemStack stack, int x, int y, int size) {
        ExposurePhotoRenderer.render(graphics, stack, x, y, size);
    }

    private static Frame frame(ItemStack stack) {
        return ((PhotographItem) stack.getItem()).getFrame(stack);
    }

    private static Optional<Weather> weather(String recorded) {
        return switch (recorded) {
            case "Clear" -> Optional.of(Weather.CLEAR);
            case "Rain", "Snow" -> Optional.of(Weather.RAIN);
            case "Thunder", "Snowstorm" -> Optional.of(Weather.THUNDER);
            default -> Optional.empty();
        };
    }
}
