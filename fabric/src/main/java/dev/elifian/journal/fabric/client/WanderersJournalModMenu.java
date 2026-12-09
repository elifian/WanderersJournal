package dev.elifian.journal.fabric.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.elifian.journal.common.client.config.JournalConfigScreen;

public final class WanderersJournalModMenu implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return JournalConfigScreen::new;
    }
}
