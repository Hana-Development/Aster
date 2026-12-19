package org.hanayori.aster.hologram;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.hanayori.aster.component.DependsOn;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.packet.PacketService;
import org.hanayori.aster.schedule.Schedulers;

import java.util.Collection;
import java.util.UUID;

@Service
@DependsOn(PacketService.class)
public class HologramService implements Listener, PacketListener {

    private final PacketListenerCommon listener;

    public HologramService() {
        this.listener = PacketEvents.getAPI().getEventManager().registerListener(this, PacketListenerPriority.MONITOR);
        Schedulers.getAsyncScheduler().runTimer(this::tick, 1L, 5L);
    }

    @PostDestroy
    public void onPostDestroy() {
        PacketEvents.getAPI().getEventManager().unregisterListener(this.listener);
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

    // The client drops every entity on this packet, sent on respawn and world change. Folia fires no Bukkit event for either.
    @Override
    public void onPacketSend(PacketSendEvent event) {
        if (event.getPacketType() == PacketType.Play.Server.RESPAWN) {
            this.forget(event.getUser().getUUID());
        }
    }
}
