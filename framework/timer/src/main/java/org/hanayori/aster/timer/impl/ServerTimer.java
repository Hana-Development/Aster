package org.hanayori.aster.timer.impl;

import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.timer.TimerService;

import java.util.concurrent.TimeUnit;

public class ServerTimer extends TimerBase {

    private final TimerService service;

    public ServerTimer(JavaPlugin plugin, TimerService service, String id, long duration) {
        this(plugin, service, id, duration, TimeUnit.MILLISECONDS);
    }

    public ServerTimer(JavaPlugin plugin, TimerService service, String id, long duration, TimeUnit timeUnit) {
        super(plugin, id, duration, timeUnit);
        this.service = service;
    }

    @Override
    protected void onFinish() {
        if (service != null) {
            service.removeServerTimer(id);
        }
    }
}
