package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
//#if MC >= 26.1
//$$ import net.minecraft.network.chat.FontDescription;
//#else
import net.minecraft.network.chat.Style;
//#endif

public record JournalTypeface(ResourceLocation id, ResourceLocation font, String name, int order) {

    public static final JournalTypeface PIXEL = new JournalTypeface(WanderersJournal.id("pixel"), WanderersJournal.id("quill_pixel"), "config.wanderers_journal.client.interface.font.pixel", 0);
    public static final JournalTypeface SCRIPT = new JournalTypeface(WanderersJournal.id("script"), WanderersJournal.id("quill_script"), "config.wanderers_journal.client.interface.font.script", 1);
    public static final JournalTypeface VANILLA = new JournalTypeface(WanderersJournal.id("vanilla"), Style.DEFAULT_FONT, "config.wanderers_journal.client.interface.font.vanilla", 2);

    public Component title() {
        return Component.translatableWithFallback(name, name);
    }
}
