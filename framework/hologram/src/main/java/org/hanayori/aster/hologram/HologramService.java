package org.hanayori.aster.hologram;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.hanayori.aster.component.DependsOn;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.packet.PacketService;
import org.hanayori.aster.schedule.Schedulers;

import java.util.Collection;
import java.util.UUID;

@Service
@DependsOn(PacketService.class)
public class HologramService implements Listener {

    public HologramService() {
        Schedulers.getAsyncScheduler().runTimer(this::tick, 1L, 5L);
    }

    @PostDestroy
    public void onPostDestroy() {
        Hologram.SPAWNED.forEach(Hologram::hideAll);
        Hologram.SPAWNED.clear();
    }

    private void tick() {
        long now = System.currentTimeMillis();
        Collection<? extends Player> players = Bukkit.getOnlinePlayers();

        for (Hologram hologram : Hologram.SPAWNED) {
            for (Player player : players) {
                hologram.updateShownState(player);
            }

            long interval = hologram.getUpdateInterval();
            if (interval > 0 && now >= hologram.nextRefresh) {
                hologram.nextRefresh = now + interval * 50L;
                hologram.update();
            }
        }
    }

    private void forget(UUID uuid) {
        for (Hologram hologram : Hologram.SPAWNED) {
            hologram.forget(uuid);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.forget(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        this.forget(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        this.forget(event.getPlayer().getUniqueId());
    }
}
