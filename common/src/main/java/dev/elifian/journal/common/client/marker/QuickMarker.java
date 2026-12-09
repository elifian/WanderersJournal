package dev.elifian.journal.common.client.marker;

import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.client.gui.JournalScreen;
import dev.elifian.journal.common.client.gui.JournalToast;
import dev.elifian.journal.common.client.gui.MapSection;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.notice.JournalNotice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class QuickMarker {

    private QuickMarker() {
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        while (MarkerKeys.QUICK.consumeClick()) {
            if (player != null && minecraft.screen == null) place(player, player.getBlockX(), player.getBlockZ());
        }
    }

    public static void place(LocalPlayer player, int x, int z) {
        if (!ClientModules.enabled(JournalModule.MARKERS)) return;
        ItemStack journal = ServerJournal.journal(player);
        if (journal.isEmpty()) {
            JournalToast.notice(JournalNotice.Kind.JOURNAL, Component.translatable("message.wanderers_journal.no_journal"));
            return;
        }
        JournalScreen.open(journal, MapSection.ID);
        MarkerEditor.open(player.level().dimension(), x, z);
    }
}
