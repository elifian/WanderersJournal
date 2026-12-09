package dev.elifian.journal.common;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WanderersJournal {

    public static final String MOD_ID = "wanderers_journal";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private WanderersJournal() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static MutableComponent text(String key, Object... args) {
        return Component.translatable("journal." + MOD_ID + "." + key, args);
    }
}
