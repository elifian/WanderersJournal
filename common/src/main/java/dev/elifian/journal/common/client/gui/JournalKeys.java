package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.notice.JournalNotice;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.WanderersJournal;
//#endif

public final class JournalKeys {

//#if MC >= 26.1
    //$$ public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(WanderersJournal.id("journal"));
//#endif
    public static final KeyMapping OPEN = new KeyMapping("key.wanderers_journal.open", InputConstants.KEY_I, "key.categories.wanderers_journal");
    public static final KeyMapping MAP = new KeyMapping("key.wanderers_journal.map", InputConstants.KEY_M, "key.categories.wanderers_journal");
    public static final KeyMapping MINIMAP = new KeyMapping("key.wanderers_journal.minimap", InputConstants.UNKNOWN.getValue(), "key.categories.wanderers_journal");

    private JournalKeys() {
    }

    public static void tick(Minecraft minecraft) {
        while (OPEN.consumeClick()) open(minecraft, null);
        while (MAP.consumeClick()) open(minecraft, MapSection.ID);
        while (MINIMAP.consumeClick()) ClientSettings.toggleMinimap();
    }

    private static void open(Minecraft minecraft, ResourceLocation section) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.screen != null || !ServerJournal.usable()) return;
        ItemStack journal = ServerJournal.journal(player);
        if (journal.isEmpty()) {
            JournalToast.notice(JournalNotice.Kind.JOURNAL, Component.translatable("message.wanderers_journal.no_journal"));
        } else if (section == null) {
            JournalScreen.open(journal);
        } else {
            JournalScreen.open(journal, section);
        }
    }
}
