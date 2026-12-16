package org.hanayori.aster.locale;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.minimessage.translation.MiniMessageTranslationStore;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.AsterLoader;
import org.hanayori.aster.component.Inject;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.PostInit;
import org.hanayori.aster.util.logger.Log;
import org.intellij.lang.annotations.Subst;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * One plugin's translations, added to Adventure's {@link GlobalTranslator} so {@code Component.translatable(key)}
 * works. Extend it with an {@code @Service} class; files are {@code <directory>/<locale>.yml} in your jar, copied
 * to your data folder when missing and loaded from there.
 */
public abstract class LocaleBundle {

    @Inject
    private LocaleService service;

    private final String directory;
    private @Nullable MiniMessageTranslationStore store;

    protected LocaleBundle() {
        this("locales");
    }

    /**
     * @param directory the folder in your jar and data folder holding the locale files
     */
    protected LocaleBundle(@NotNull String directory) {
        this.directory = directory;
    }

    /**
     * The locale used when a player's has no translation, {@code en_US} unless overridden.
     */
    public @NotNull Locale defaultLocale() {
        return this.service.getDefaultLocale();
    }

    @PostInit
    public final void onPostInit() {
        this.load();
    }

    @PostDestroy
    public final void onPostDestroy() {
        this.unload();
    }

    /**
     * (Re)loads every locale file.
     */
    public synchronized void load() {
        this.unload();
        JavaPlugin plugin = AsterLoader.getPlugin(this.getClass());
        File folder = new File(plugin.getDataFolder(), this.directory);
        this.copyDefaults(plugin, folder);

        @Subst("plugin") String id = plugin.getName().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
        MiniMessageTranslationStore store = MiniMessageTranslationStore.create(Key.key("aster", id));
        store.defaultLocale(this.defaultLocale());
        File[] files = folder.listFiles();
        if (files != null) {
            for (File file : files) {
                try {
                    this.loadFile(store, file);
                } catch (RuntimeException e) {
                    Log.warn(e, "Failed to load locale file %s", file);
                }
            }
        }

        this.store = store;
        GlobalTranslator.translator().addSource(store);
        this.service.register(this);
    }

    public synchronized void unload() {
        if (this.store != null) {
            GlobalTranslator.translator().removeSource(this.store);
            this.store = null;
        }
        this.service.unregister(this);
    }

    private void loadFile(MiniMessageTranslationStore store, File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || !name.substring(dot + 1).equalsIgnoreCase("yml")) {
            return;
        }
        Locale locale = LocaleService.parseLocale(name.substring(0, dot));
        store.registerAll(locale, flatten(YamlConfiguration.loadConfiguration(file)));
    }

    /**
     * Nested keys become dotted keys; a list at {@code key} becomes {@code key.0}, {@code key.1}, ...
     */
    private static Map<String, String> flatten(YamlConfiguration yaml) {
        Map<String, String> map = new HashMap<>();
        for (String key : yaml.getKeys(true)) {
            if (yaml.isConfigurationSection(key)) {
                continue;
            }
            if (yaml.isList(key)) {
                List<String> lines = yaml.getStringList(key);
                for (int i = 0; i < lines.size(); i++) {
                    map.put(key + "." + i, lines.get(i));
                }
            } else {
                map.put(key, String.valueOf(yaml.get(key)));
            }
        }
        return map;
    }

    private void copyDefaults(JavaPlugin plugin, File folder) {
        String prefix = this.directory + "/";
        try (JarFile jar = new JarFile(new File(this.getClass().getProtectionDomain().getCodeSource().getLocation().toURI()))) {
            for (JarEntry entry : jar.stream().toList()) {
                String name = entry.getName();
                if (entry.isDirectory() || !name.startsWith(prefix) || name.indexOf('/', prefix.length()) >= 0) {
                    continue;
                }
                File target = new File(folder, name.substring(prefix.length()));
                if (target.exists()) {
                    continue;
                }
                Files.createDirectories(folder.toPath());
                try (InputStream in = jar.getInputStream(entry)) {
                    Files.copy(in, target.toPath());
                }
            }
        } catch (IOException | URISyntaxException e) {
            throw new IllegalStateException("Failed to copy locale files of " + plugin.getName(), e);
        }
        folder.mkdirs();
    }
}
