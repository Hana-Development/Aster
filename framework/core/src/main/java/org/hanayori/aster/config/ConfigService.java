package org.hanayori.aster.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.AsterLoader;
import org.hanayori.aster.component.ComponentContainer;
import org.hanayori.aster.component.ComponentProcessor;
import org.hanayori.aster.component.Service;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class ConfigService implements Listener, ComponentProcessor {

    private final Map<Plugin, List<Serializer<?>>> serializers = new ConcurrentHashMap<>();

    /**
     * Reads the file into the fields. Keys missing from the file keep their current values.
     */
    public void load(@NotNull ConfigFile config) {
        JavaPlugin plugin = AsterLoader.getPlugin(config.getClass());
        File file = file(plugin, config);
        if (!file.exists()) {
            return;
        }

        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalStateException("Failed to load " + file, e);
        }
        this.mapper(plugin).withKeyStyle(config.getKeyStyle()).populate(config, toMap(yaml));
    }

    /**
     * Writes every field to the file, dropping keys that no longer have a field.
     */
    public void save(@NotNull ConfigFile config) {
        JavaPlugin plugin = AsterLoader.getPlugin(config.getClass());
        File file = file(plugin, config);
        Mapper mapper = this.mapper(plugin).withKeyStyle(config.getKeyStyle());
        YamlConfiguration yaml = new YamlConfiguration();
        mapper.serializeFields(config).forEach((key, value) -> {
            if (value instanceof Map<?, ?> map) {
                yaml.createSection(key, map);
            } else {
                yaml.set(key, value);
            }
        });
        comments(yaml, mapper, config, "");

        try {
            yaml.save(file);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save " + file, e);
        }
    }

    /**
     * Adds a serializer to the configs of the plugin whose jar holds its class, for configs loaded after this call.
     * {@code @Service} serializers are added automatically.
     */
    public void addSerializer(Serializer<?> serializer) {
        JavaPlugin plugin = AsterLoader.getPlugin(serializer.getClass());
        this.serializers.computeIfAbsent(plugin, key -> new CopyOnWriteArrayList<>()).add(serializer);
    }

    public Mapper mapper(JavaPlugin plugin) {
        return Mapper.of(AsterLoader.getContainer(plugin), this.serializers.getOrDefault(plugin, List.of()));
    }

    @Override
    public void process(ComponentContainer container, Object component) {
    }

    /**
     * Loads then saves each config as it is created: missing keys get the field default, unknown keys are dropped.
     */
    @Override
    public void init(ComponentContainer container, Object component) {
        if (component instanceof ConfigFile config) {
            this.load(config);
            this.save(config);
        }
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        this.serializers.remove(event.getPlugin());
    }

    private static File file(JavaPlugin plugin, ConfigFile config) {
        return new File(plugin.getDataFolder(), config.getFileName());
    }

    private static void comments(YamlConfiguration yaml, Mapper mapper, Object object, String prefix) {
        for (Field field : Mapper.fields(object.getClass())) {
            String path = prefix + mapper.key(field);
            Comment comment = field.getAnnotation(Comment.class);
            if (comment != null) {
                yaml.setComments(path, List.of(comment.value()));
            }

            Object value = Mapper.get(field, object);
            if (value != null && mapper.isObject(value)) {
                comments(yaml, mapper, value, path + ".");
            }
        }
    }

    private static Map<String, Object> toMap(ConfigurationSection section) {
        Map<String, Object> map = new LinkedHashMap<>();
        section.getValues(false).forEach((key, value) -> map.put(key, value instanceof ConfigurationSection child ? toMap(child) : value));
        return map;
    }
}
