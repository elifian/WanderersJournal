package dev.elifian.journal.common.item;

import dev.elifian.journal.common.item.ink.InkSettings;
import dev.elifian.journal.common.item.ink.JournalInk;
import dev.elifian.journal.common.item.ink.RainbowText;
import dev.elifian.journal.common.map.MapServer;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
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

public class JournalItem extends Item {

    public JournalItem(Properties properties) {
        super(properties);
    }

    @Override
//#if MC >= 26.1
    //$$ public InteractionResult use(Level level, Player player, InteractionHand hand) {
//#else
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
//#endif
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) JournalItems.openScreen(stack);
        else MapServer.opened((ServerPlayer) player, JournalItems.identify(stack));
//#if MC >= 26.1
        //$$ return InteractionResult.SUCCESS;
//#else
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
//#endif
    }

    @Override
//#if MC >= 26.1
    //$$ public void onCraftedBy(ItemStack stack, Player player) {
//#else
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
//#endif
        if (!player.level().isClientSide()) JournalItems.identify(stack);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        return action == ClickAction.SECONDARY && slot.allowModification(player) && load(stack, slot.getItem(), player);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        return action == ClickAction.SECONDARY && slot.allowModification(player) && load(stack, other, player);
    }

    private static boolean load(ItemStack journal, ItemStack source, Player player) {
        DyeColor color = null;
        boolean multi = source.is(JournalInk.PRISMATIC_SOURCES);
        if (!multi) {
            for (DyeColor dye : DyeColor.values()) {
                if (!source.is(JournalInk.sources(dye))) continue;
                color = dye;
                break;
            }
            if (color == null) return false;
        }
        InkSettings settings = InkSettings.current();
        long perItem = multi ? (long) settings.blocksPerDye() * settings.multiDyeMultiplier() : settings.blocksPerDye();
        int blocks = (int) Math.min(Integer.MAX_VALUE, perItem * source.getCount());
        if (multi) JournalInk.addUniversal(journal, blocks);
        else JournalInk.add(journal, color, blocks);
        source.setCount(0);
        player.playSound(SoundEvents.BOTTLE_FILL, 0.8f, 1.0f);
        return true;
    }

    @Override
//#if MC >= 26.1
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
//#else
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Consumer<Component> tooltip = lines::add;
//#endif
        if (JournalItems.hasCompass(stack)) {
            tooltip.accept(Component.translatable("item.wanderers_journal.journal.compass").withStyle(ChatFormatting.GRAY));
        }
        if (!JournalItems.shiftHeld()) {
            summarizeInk(stack, tooltip);
            return;
        }
        for (DyeColor dye : DyeColor.values()) {
            int blocks = JournalInk.dye(stack, dye);
            if (blocks > 0) {
                tooltip.accept(Component.translatable("item.wanderers_journal.journal.ink", Component.translatable("color.minecraft." + dye.getName()).withStyle(Style.EMPTY.withColor(JournalInk.color(dye))), JournalInk.drops(blocks)).withStyle(ChatFormatting.GRAY));
            }
        }
        addUniversalInk(stack, tooltip);
    }

    private static void summarizeInk(ItemStack stack, Consumer<Component> tooltip) {
        MutableComponent swatches = Component.empty();
        long total = 0;
        for (DyeColor dye : DyeColor.values()) {
            int blocks = JournalInk.dye(stack, dye);
            if (blocks <= 0) continue;
            swatches.append(Component.literal("\u25A0").withStyle(Style.EMPTY.withColor(JournalInk.color(dye))));
            total += blocks;
        }
        if (total > 0) {
            tooltip.accept(Component.translatable("item.wanderers_journal.journal.inks", swatches, JournalInk.drops(total)).withStyle(ChatFormatting.GRAY));
        }
        addUniversalInk(stack, tooltip);
    }

    private static void addUniversalInk(ItemStack stack, Consumer<Component> tooltip) {
        int universal = JournalInk.universal(stack);
        if (universal > 0) {
            tooltip.accept(Component.translatable("item.wanderers_journal.journal.ink", RainbowText.of(Component.translatable("item.wanderers_journal.journal.ink.prismatic").getString()), JournalInk.drops(universal)).withStyle(ChatFormatting.GRAY));
        }
    }
}
