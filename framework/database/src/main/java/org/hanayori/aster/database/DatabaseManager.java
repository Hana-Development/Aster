package org.hanayori.aster.database;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.AsterLoader;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.Mapper;
import org.hanayori.aster.database.credential.StorageCredentials;
import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.schedule.Schedulers;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;

/**
 * Opens databases for plugins (usually your {@code Plugin}) and closes them automatically after the plugin disables.
 */
@Service
public class DatabaseManager implements Listener {

    private final Map<Plugin, List<AutoCloseable>> open = new ConcurrentHashMap<>();

    /**
     * Entity storage on any {@link StorageType}, used the same way on each.
     */
    public StorageService storage(JavaPlugin plugin, StorageCredentials credentials) {
        Mapper mapper = Mapper.of(AsterLoader.getContainer(plugin), List.of());
        return this.track(plugin, new StorageService(plugin, credentials, mapper));
    }

    /**
     * Raw SQL: the query builder and migrations.
     */
    public SqlService sql(JavaPlugin plugin, DatabaseConfiguration configuration) {
        return this.track(plugin, new SqlService(plugin, configuration));
    }

    private <T extends AutoCloseable> T track(Plugin plugin, T database) {
        this.open.computeIfAbsent(plugin, ignored -> new CopyOnWriteArrayList<>()).add(database);
        return database;
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        Plugin plugin = event.getPlugin();
        List<AutoCloseable> databases = this.open.get(plugin);
        if (databases != null) {
            // a tick later, so the plugin can still save in its own disable logic
            Schedulers.getGlobalScheduler().run(() -> {
                if (this.open.remove(plugin, databases)) {
                    close(plugin, databases);
                }
            });
        }
    }

    @PostDestroy
    public void onPostDestroy() {
        this.open.forEach(DatabaseManager::close);
        this.open.clear();
    }

    private static void close(Plugin plugin, List<AutoCloseable> databases) {
        for (AutoCloseable database : databases) {
            try {
                database.close();
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Failed to close database", e);
            }
        }
    }
}
