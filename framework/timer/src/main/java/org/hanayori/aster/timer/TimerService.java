package org.hanayori.aster.timer;

import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.timer.impl.PlayerTimer;
import org.hanayori.aster.timer.impl.ServerTimer;
import org.hanayori.aster.timer.impl.TimerBase;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class TimerService implements Listener {

    private final JavaPlugin plugin;
    private final Map<String, ServerTimer> serverTimers = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, PlayerTimer>> playerTimers = new ConcurrentHashMap<>();

    public ServerTimer createServerTimer(String id, long duration) {
        return createServerTimer(id, duration, TimeUnit.MILLISECONDS);
    }

    public ServerTimer createServerTimer(String id, long duration, TimeUnit unit) {
        ServerTimer existing = serverTimers.get(id);
        if (existing != null && existing.isRunning()) {
            existing.cancel();
        }
        ServerTimer timer = new ServerTimer(plugin, this, id, duration, unit);
        serverTimers.put(id, timer);
        return timer;
    }

    public ServerTimer getServerTimer(String id) {
        return serverTimers.get(id);
    }

    public void removeServerTimer(String id) {
        serverTimers.remove(id);
    }

    public PlayerTimer createPlayerTimer(String id, Player player, long duration) {
        return createPlayerTimer(id, player, duration, TimeUnit.MILLISECONDS);
    }

    public PlayerTimer createPlayerTimer(String id, Player player, long duration, TimeUnit unit) {
        Map<String, PlayerTimer> userMap = playerTimers.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>());
        PlayerTimer existing = userMap.get(id);
        if (existing != null && existing.isRunning()) {
            existing.cancel();
        }
        PlayerTimer timer = new PlayerTimer(plugin, this, id, player, duration, unit);
        userMap.put(id, timer);
        return timer;
    }

    public PlayerTimer getPlayerTimer(String id, Player player) {
        Map<String, PlayerTimer> userMap = playerTimers.get(player.getUniqueId());
        return userMap != null ? userMap.get(id) : null;
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        serverTimers.values().removeIf(timer -> cancelIfFrom(timer, event.getPlugin()));
        playerTimers.values().forEach(timers -> timers.values().removeIf(timer -> cancelIfFrom(timer, event.getPlugin())));
    }

    private static boolean cancelIfFrom(TimerBase timer, org.bukkit.plugin.Plugin plugin) {
        if (!timer.hasCallbackFrom(plugin)) {
            return false;
        }
        timer.cancel();
        return true;
    }

    /**
     * Cancels every timer, on shutdown.
     */
    @PostDestroy
    public void onPostDestroy() {
        serverTimers.values().forEach(ServerTimer::cancel);
        playerTimers.values().forEach(timers -> timers.values().forEach(PlayerTimer::cancel));
    }

    public void removePlayerTimer(String id, UUID uuid) {
        Map<String, PlayerTimer> userMap = playerTimers.get(uuid);
        if (userMap != null) {
            userMap.remove(id);
            if (userMap.isEmpty()) {
                playerTimers.remove(uuid);
            }
        }
    }
}
