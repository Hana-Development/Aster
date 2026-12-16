package org.hanayori.aster.movement;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.hanayori.aster.component.ComponentContainer;
import org.hanayori.aster.component.ComponentProcessor;
import org.hanayori.aster.component.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class MovementService implements Listener, ComponentProcessor {

    private final List<MovementListener> handlers = new CopyOnWriteArrayList<>();

    @Override
    public void process(ComponentContainer container, Object component) {
        if (component instanceof MovementListener handler) {
            this.handlers.add(handler);
        }
    }

    @Override
    public void destroy(ComponentContainer container, Object component) {
        this.handlers.remove(component);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (this.handlers.isEmpty()) {
            return;
        }

        Location to = event.getTo();
        Location from = event.getFrom();

        if (from.getYaw() != to.getYaw() || from.getPitch() != to.getPitch()) {
            for (MovementListener handler : this.handlers) {
                handler.onHeadRotate(event.getPlayer(), from, to);
            }
        }

        if (from.getBlockX() == to.getBlockX()
            && from.getBlockY() == to.getBlockY()
            && from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        for (MovementListener handler : this.handlers) {
            handler.onMove(event.getPlayer(), from, to);
        }
    }
}
