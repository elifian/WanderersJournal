package dev.elifian.journal.common.client.config;

import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.config.ConfigFile;
import dev.elifian.journal.common.config.ServerSettings;
import dev.elifian.journal.common.config.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

enum ConfigTab {

    CLIENT("client", ClientSettings.FILE) {
        @Override
        @Nullable Component unavailable() {
            return null;
        }

        @Override
        String text(String path, Setting<?> setting) {
            return setting.text();
        }

        @Override
        void change(String path, Setting<?> setting, String text, boolean done) {
            if (!setting.applyText(text)) return;
            if (done) file.commit();
            else file.apply();
        }
    },

    SERVER("server", ServerSettings.FILE) {
        @Override
        @Nullable Component unavailable() {
            if (Minecraft.getInstance().getConnection() == null) {
                return Component.translatable("config.wanderers_journal.offline");
            }
            if (!ServerJournal.present()) return Component.translatable("config.wanderers_journal.absent");
            return ClientServerSettings.editable() ? null : Component.translatable("config.wanderers_journal.denied");
        }

        @Override
        @Nullable String text(String path, Setting<?> setting) {
            return ClientServerSettings.text(path);
        }

        @Override
        void change(String path, Setting<?> setting, String text, boolean done) {
            if (done) ClientServerSettings.edit(path, text);
        }
    };

    final String id;
    final ConfigFile file;

    ConfigTab(String id, ConfigFile file) {
        this.id = id;
        this.file = file;
    }

    Component title() {
        return Component.translatable("config.wanderers_journal.tab." + id);
    }

    String key(String path) {
        return "config.wanderers_journal." + id + "." + path;
    }

    abstract @Nullable Component unavailable();

    abstract @Nullable String text(String path, Setting<?> setting);

    abstract void change(String path, Setting<?> setting, String text, boolean done);
}
