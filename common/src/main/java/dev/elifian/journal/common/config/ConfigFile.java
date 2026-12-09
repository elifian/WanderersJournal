package dev.elifian.journal.common.config;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.platform.Services;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import org.jetbrains.annotations.Nullable;

public final class ConfigFile {

    private final Path file;
    private final String header;
    private final Runnable apply;
    private final List<SettingGroup> groups;
    private long stamp = Long.MIN_VALUE;

    public ConfigFile(String name, String header, Runnable apply, SettingGroup... groups) {
        this(name, header, apply, List.of(groups));
    }

    public ConfigFile(String name, String header, Runnable apply, List<SettingGroup> groups) {
        this.file = Services.PLATFORM.configDirectory().resolve(WanderersJournal.MOD_ID).resolve(name);
        this.header = header;
        this.apply = apply;
        this.groups = groups;
    }

    public List<SettingGroup> groups() {
        return groups;
    }

    public @Nullable Setting<?> setting(String path) {
        for (SettingGroup group : groups) {
            for (Setting<?> setting : group.settings()) if (group.path(setting).equals(path)) return setting;
        }
        return null;
    }

    public void load() {
        List<String> problems = Files.isRegularFile(file) ? read() : List.of();
        report(problems);
        apply.run();
        if (problems.isEmpty()) save();
    }

    public void watch(Executor owner) {
        ConfigWatcher.watch(file, () -> owner.execute(this::refresh));
    }

    public void unwatch() {
        ConfigWatcher.unwatch(file);
    }

    public void apply() {
        apply.run();
    }

    public void commit() {
        apply.run();
        save();
    }

    public void refresh() {
        long current = stamp();
        if (current == stamp) return;
        stamp = current;
        if (!Files.isRegularFile(file)) return;
        List<String> problems = read();
        if (problems.isEmpty()) WanderersJournal.LOGGER.info("Applied the edited {}", file);
        report(problems);
        apply.run();
    }

    private List<String> read() {
        stamp = stamp();
        Map<String, Object> root;
        try {
            root = Json5Reader.parse(Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException exception) {
            return List.of("cannot read the file, keeping the settings in use: " + exception.getMessage());
        }
        List<String> problems = new ArrayList<>();
        for (SettingGroup group : groups) {
            Map<?, ?> section = root.get(group.id()) instanceof Map<?, ?> map ? map : Map.of();
            for (Setting<?> setting : group.settings()) {
                if (!setting.apply(section)) {
                    problems.add(group.id() + "." + setting.key() + " must be " + setting.expected() + ", keeping " + setting.written());
                }
            }
        }
        return problems;
    }

    private void report(List<String> problems) {
        for (String problem : problems) WanderersJournal.LOGGER.error("{}: {}", file, problem);
    }

    public void save() {
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(temporary, render(), StandardCharsets.UTF_8);
            replace(temporary);
            stamp = stamp();
        } catch (IOException exception) {
            WanderersJournal.LOGGER.warn("Cannot write {}", file, exception);
        }
    }

    private void replace(Path temporary) throws IOException {
        try {
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String render() {
        Json5Writer writer = new Json5Writer(header);
        for (SettingGroup group : groups) {
            writer.comment(group.comment()).object(group.id());
            for (Setting<?> setting : group.settings()) {
                writer.comment(setting.fileComment()).value(setting.key(), setting.written());
            }
            writer.close();
        }
        return writer.text();
    }

    private long stamp() {
        try {
            BasicFileAttributes attributes = Files.readAttributes(file, BasicFileAttributes.class);
            return attributes.lastModifiedTime().toMillis() * 31L + attributes.size();
        } catch (IOException exception) {
            return Long.MIN_VALUE;
        }
    }
}
