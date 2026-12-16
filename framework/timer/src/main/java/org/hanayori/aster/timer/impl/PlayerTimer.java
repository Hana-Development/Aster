package org.hanayori.aster.timer.impl;

import com.google.common.base.Preconditions;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.schedule.Schedulers;
import org.hanayori.aster.timer.TimerService;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class PlayerTimer extends TimerBase {

    private final TimerService service;

    @Getter
    private final UUID playerUuid;

    public PlayerTimer(JavaPlugin plugin, TimerService service, String id, Player player, long duration) {
        this(plugin, service, id, player, duration, TimeUnit.MILLISECONDS);
    }

    public PlayerTimer(JavaPlugin plugin, TimerService service, String id, Player player, long duration, TimeUnit timeUnit) {
        super(plugin, id, duration, timeUnit);
        this.service = service;
        this.playerUuid = player.getUniqueId();
    }

    @Override
    protected ScheduledTask schedule(Runnable tickTask, long ticks, boolean async) {
        if (async) {
            return super.schedule(tickTask, ticks, true);
        }

        return Schedulers.getEntityScheduler(getPlayer(), this::cancel).runTimer(tickTask, ticks, ticks);
    }

    @Override
    protected void onFinish() {
        if (service != null) {
            service.removePlayerTimer(id, playerUuid);
        }
    }

    public @NotNull Player getPlayer() {
        return Preconditions.checkNotNull(Bukkit.getPlayer(this.playerUuid), "This should not be happened.");
    }
}
