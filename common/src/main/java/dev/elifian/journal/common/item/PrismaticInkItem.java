package dev.elifian.journal.common.item;

import dev.elifian.journal.common.config.ServerSettings;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
//#if MC >= 26.1
//$$ import net.minecraft.core.component.DataComponents;
//$$ import net.minecraft.world.entity.animal.feline.Cat;
//$$ import net.minecraft.world.entity.animal.sheep.Sheep;
//$$ import net.minecraft.world.entity.animal.wolf.Wolf;
//#else
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
//#endif

public final class PrismaticInkItem extends Item {

    private static final Set<String> BLOCKS = Set.of("wool", "carpet", "concrete", "concrete_powder", "terracotta", "glazed_terracotta", "stained_glass", "stained_glass_pane", "candle");

    public PrismaticInkItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Block recoloured = recoloured(state.getBlock(), level);
        if (recoloured == null || player == null || !ServerSettings.prismaticDyeing()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.setBlock(pos, recoloured.withPropertiesOf(state), Block.UPDATE_ALL);
            used(player, context.getItemInHand(), level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        }
//#if MC >= 26.1
        //$$ return InteractionResult.SUCCESS;
//#else
        return InteractionResult.sidedSuccess(level.isClientSide());
//#endif
    }

    public static InteractionResult dye(Player player, LivingEntity target, ItemStack stack) {
        if (player.isSpectator() || !stack.is(JournalItems.multiDyeItem()) || !ServerSettings.prismaticDyeing()) {
            return InteractionResult.PASS;
        }
        Level level = player.level();
        if (target instanceof Sheep sheep) {
            if (!level.isClientSide()) sheep.setColor(another(sheep.getColor(), level));
        } else if (target instanceof Wolf wolf && wolf.isTame()) {
//#if MC >= 26.1
            //$$ if (!level.isClientSide()) wolf.setComponent(DataComponents.WOLF_COLLAR, another(wolf.getCollarColor(), level));
//#else
            if (!level.isClientSide()) recolourCollar(wolf, another(wolf.getCollarColor(), level));
//#endif
        } else if (target instanceof Cat cat && cat.isTame()) {
//#if MC >= 26.1
            //$$ if (!level.isClientSide()) cat.setComponent(DataComponents.CAT_COLLAR, another(cat.getCollarColor(), level));
//#else
            if (!level.isClientSide()) recolourCollar(cat, another(cat.getCollarColor(), level));
//#endif
        } else {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) used(player, stack, level, target.getX(), target.getY(0.5), target.getZ());
//#if MC >= 26.1
        //$$ return InteractionResult.SUCCESS;
//#else
        return InteractionResult.sidedSuccess(level.isClientSide());
//#endif
    }

    private static void used(Player player, ItemStack stack, Level level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1.0f, 1.0f);
        if (!player.hasInfiniteMaterials()) stack.shrink(1);
    }

    private static DyeColor another(DyeColor current, Level level) {
        DyeColor[] colours = DyeColor.values();
        return colours[(current.ordinal() + 1 + level.getRandom().nextInt(colours.length - 1)) % colours.length];
    }

    private static Block recoloured(Block block, Level level) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (!id.getNamespace().equals("minecraft")) return null;
        for (DyeColor colour : DyeColor.values()) {
            String prefix = colour.getName() + "_";
            if (!id.getPath().startsWith(prefix)) continue;
            String kind = id.getPath().substring(prefix.length());
            if (!BLOCKS.contains(kind)) continue;
            ResourceLocation dyed = ResourceLocation.withDefaultNamespace(another(colour, level).getName() + "_" + kind);
            return BuiltInRegistries.BLOCK.get(dyed);
        }
        return null;
    }

//#if MC < 26.1
    private static void recolourCollar(TamableAnimal pet, DyeColor colour) {
        CompoundTag tag = pet.saveWithoutId(new CompoundTag());
        tag.putByte("CollarColor", (byte) colour.getId());
        pet.load(tag);
    }
//#endif
}
