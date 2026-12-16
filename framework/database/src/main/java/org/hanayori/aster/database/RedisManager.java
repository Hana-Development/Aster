package org.hanayori.aster.database;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.database.credential.RedisCredentials;
import org.hanayori.aster.schedule.Schedulers;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RedisManager implements Listener {

    private final Map<Plugin, RedisService> services = new ConcurrentHashMap<>();

    /**
     * Connects to Redis for {@code plugin} (usually your {@code Plugin}), closing its previous connection.
     * It is closed automatically after the plugin disables.
     */
    public RedisService create(JavaPlugin plugin, RedisCredentials credentials) {
        RedisService service = new RedisService(plugin, credentials);
        RedisService previous = this.services.put(plugin, service);
        if (previous != null) {
            previous.close();
        }
        return service;
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        Plugin plugin = event.getPlugin();
        RedisService service = this.services.get(plugin);
        if (service != null) {
            Schedulers.getGlobalScheduler().run(() -> {
                if (this.services.remove(plugin, service)) {
                    service.close();
                }
            });
        }
    }

    @PostDestroy
    public void onPostDestroy() {
        this.services.values().forEach(RedisService::close);
        this.services.clear();
    }
}
