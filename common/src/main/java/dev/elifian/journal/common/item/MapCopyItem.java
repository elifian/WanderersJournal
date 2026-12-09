package dev.elifian.journal.common.item;

import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.notice.JournalNotice;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
//#if MC >= 26.1
//$$ import net.minecraft.world.InteractionResult;
//$$ import net.minecraft.world.item.component.TooltipDisplay;
//#else
import java.util.List;
import net.minecraft.world.InteractionResultHolder;
//#endif

public final class MapCopyItem extends Item {

    public MapCopyItem(Properties properties) {
        super(properties);
    }

    @Override
//#if MC >= 26.1
    //$$ public InteractionResult use(Level level, Player player, InteractionHand hand) {
//#else
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
//#endif
        ItemStack stack = player.getItemInHand(hand);
        MapCopy copy = stack.get(JournalItems.mapCopy());
//#if MC >= 26.1
        //$$ if (copy == null) return InteractionResult.PASS;
//#else
        if (copy == null) return InteractionResultHolder.pass(stack);
//#endif
//#if MC >= 26.1
        //$$ if (level.isClientSide()) return InteractionResult.SUCCESS;
//#else
        if (level.isClientSide()) return InteractionResultHolder.success(stack);
//#endif
        MapServer server = MapServer.current();
        if (server == null || !server.share(copy.owner(), (ServerPlayer) player)) {
            JournalNotice.send((ServerPlayer) player, JournalNotice.Kind.MAP, Component.translatable("item.wanderers_journal.map_copy.own"));
//#if MC >= 26.1
            //$$ return InteractionResult.FAIL;
//#else
            return InteractionResultHolder.fail(stack);
//#endif
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 1.0f, 1.0f);
        JournalNotice.send((ServerPlayer) player, JournalNotice.Kind.MAP, Component.translatable("item.wanderers_journal.map_copy.read", copy.author()));
        stack.consume(1, player);
//#if MC >= 26.1
        //$$ return InteractionResult.SUCCESS;
//#else
        return InteractionResultHolder.success(stack);
//#endif
    }

    @Override
//#if MC >= 26.1
    //$$ public void onCraftedBy(ItemStack stack, Player player) {
        //$$ Level level = player.level();
//#else
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
//#endif
        MapServer server = MapServer.current();
        if (level.isClientSide() || server == null) return;
        String owner = server.owner((ServerPlayer) player);
        if (owner != null) stack.set(JournalItems.mapCopy(), new MapCopy(owner, player.getGameProfile().getName()));
    }

    @Override
//#if MC >= 26.1
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
//#else
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Consumer<Component> tooltip = lines::add;
//#endif
        MapCopy copy = stack.get(JournalItems.mapCopy());
        if (copy == null) {
            tooltip.accept(Component.translatable("item.wanderers_journal.map_copy.blank").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.accept(Component.translatable("item.wanderers_journal.map_copy.author", copy.author()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.accept(Component.translatable("item.wanderers_journal.map_copy.hint").withStyle(ChatFormatting.GRAY));
    }
}
