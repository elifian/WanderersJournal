package dev.elifian.journal.common.item;

import dev.elifian.journal.common.network.c2s.ScrapPasteC2SPacket;
import dev.elifian.journal.common.scrap.ScrapArea;
import dev.elifian.journal.common.scrap.ScrapService;
import dev.elifian.journal.common.scrap.ScrapSettings;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//#if MC >= 26.1
//$$ import net.minecraft.world.item.component.TooltipDisplay;
//#else
import java.util.List;
//#endif

public final class MapScrapItem extends Item {

    public MapScrapItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack stack, Slot slot, ClickAction action, Player player) {
        return action == ClickAction.SECONDARY && slot.allowModification(player) && paste(stack, slot.getItem(), player);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        return action == ClickAction.SECONDARY && slot.allowModification(player) && paste(stack, other, player);
    }

    private static boolean paste(ItemStack scrapStack, ItemStack journal, Player player) {
        MapScrap scrap = scrapStack.get(JournalItems.mapScrap());
        if (scrap == null || !JournalItems.isJournal(journal)) return false;
        if (!(player instanceof ServerPlayer serverPlayer)) {
            if (player.hasInfiniteMaterials()) JournalItems.sendToServer(new ScrapPasteC2SPacket(scrap.id()));
            return true;
        }
        if (!ScrapService.pasteEnabled()) return false;
        if (ScrapService.paste(serverPlayer, scrap.id())) scrapStack.shrink(1);
        return true;
    }

    @Override
//#if MC >= 26.1
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
//#else
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Consumer<Component> tooltip = lines::add;
//#endif
        MapScrap scrap = stack.get(JournalItems.mapScrap());
        if (scrap == null) return;
        ScrapArea area = scrap.area();
        ResourceLocation dimension = area.dimension().location();
        tooltip.accept(Component.translatableWithFallback("journal.wanderers_journal.dimension." + dimension.getNamespace() + "." + dimension.getPath(), dimension.getPath()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.wanderers_journal.map_scrap.size", area.width(), area.height()).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.wanderers_journal.map_scrap.corners", area.x(), area.z(), area.x() + area.width() - 1, area.z() + area.height() - 1).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("item.wanderers_journal.map_scrap.hint").withStyle(ChatFormatting.GRAY));
        if (ScrapSettings.current().pasteBack()) {
            tooltip.accept(Component.translatable("item.wanderers_journal.map_scrap.paste").withStyle(ChatFormatting.GRAY));
        }
    }
}
