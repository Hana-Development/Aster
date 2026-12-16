package org.hanayori.aster.timer.impl;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import lombok.Getter;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.schedule.Schedulers;
import org.hanayori.aster.timer.Timer;
import org.hanayori.aster.util.TimeFormatUtil;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;

public abstract class TimerBase implements Timer {

    protected final JavaPlugin plugin;

    @Getter
    protected final String id;
    protected final long totalDuration;
    @Getter
    protected long timeRemaining;
    protected long tickIntervalMs = 1000;

    @Getter
    protected boolean running = false;
    protected boolean paused = false;

    protected Consumer<Timer> startAction;
    protected Consumer<Timer> tickAction;
    protected Consumer<Timer> pauseAction;
    protected Consumer<Timer> resumeAction;
    protected Consumer<Timer> endAction;
    protected Consumer<Timer> cancelAction;

    private ScheduledTask task;

    public TimerBase(JavaPlugin plugin, String id, long duration, TimeUnit timeUnit) {
        this.plugin = plugin;
        this.id = id;
        this.totalDuration = timeUnit.toMillis(duration);
        this.timeRemaining = this.totalDuration;
    }

    public TimerBase(JavaPlugin plugin, String id, long duration) {
        this(plugin, id, duration, TimeUnit.MILLISECONDS);
    }

    @Override
    public Timer onStart(Consumer<Timer> consumer) {
        this.startAction = consumer;
        return this;
    }

    @Override
    public Timer onTick(Consumer<Timer> consumer) {
        this.tickAction = consumer;
        return this;
    }

    @Override
    public Timer onPause(Consumer<Timer> consumer) {
        this.pauseAction = consumer;
        return this;
    }

    @Override
    public Timer onResume(Consumer<Timer> consumer) {
        this.resumeAction = consumer;
        return this;
    }

    @Override
    public Timer onEnd(Consumer<Timer> consumer) {
        this.endAction = consumer;
        return this;
    }

    @Override
    public Timer onCancel(Consumer<Timer> consumer) {
        this.cancelAction = consumer;
        return this;
    }

    @Override
    public Timer tickInterval(long interval, TimeUnit unit) {
        this.tickIntervalMs = Math.max(50, unit.toMillis(interval));
        return this;
    }

    @Override
    public long getTimeRemaining(TimeUnit unit) {
        return unit.convert(timeRemaining, TimeUnit.MILLISECONDS);
    }

    @Override
    public void setTimeRemaining(long duration, TimeUnit unit) {
        this.timeRemaining = Math.max(0, unit.toMillis(duration));
    }

    @Override
    public void setTimeRemaining(long durationMs) {
        this.setTimeRemaining(durationMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public String getFormattedTimeRemaining() {
        return TimeFormatUtil.format((timeRemaining + 999) / 1000, TimeUnit.SECONDS, "mm:ss");
    }

    @Override
    public boolean isPause() {
        return paused;
    }

    @Override
    public void pause() {
        if (!running || paused) {
            return;
        }

        this.paused = true;

        if (pauseAction != null) {
            pauseAction.accept(this);
        }
    }

    @Override
    public void resume() {
        if (!running || !paused) {
            return;
        }

        this.paused = false;

        if (resumeAction != null) {
            resumeAction.accept(this);
        }
    }

    @Override
    public Timer start(boolean async) {
        if (running) {
            cancel();
        }

        running = true;
        paused = false;
        timeRemaining = totalDuration;

        if (startAction != null) {
            startAction.accept(this);
        }

        long ticks = Math.max(1, tickIntervalMs / 50);

        Runnable tickTask = () -> {
            if (!running) {
                cancelTask();
                return;
            }

            if (paused) {
                return;
            }

            timeRemaining -= tickIntervalMs;

            if (timeRemaining <= 0) {
                timeRemaining = 0;
                running = false;
                cancelTask();

                if (endAction != null) {
                    endAction.accept(TimerBase.this);
                }

                onFinish();
                return;
            }

            if (tickAction != null) {
                tickAction.accept(TimerBase.this);
            }
        };

        task = schedule(tickTask, ticks, async);

        return this;
    }

    /**
     * @return whether a callback of this timer was written in {@code plugin}'s jar
     */
    public boolean hasCallbackFrom(Plugin plugin) {
        ClassLoader loader = plugin.getClass().getClassLoader();
        return Stream.of(startAction, tickAction, pauseAction, resumeAction, endAction, cancelAction)
            .anyMatch(action -> action != null && action.getClass().getClassLoader() == loader);
    }

    @Override
    public void cancel() {
        if (!running) {
            return;
        }

        running = false;
        cancelTask();

        if (cancelAction != null) {
            cancelAction.accept(this);
        }

        onFinish();
    }

    protected ScheduledTask schedule(Runnable tickTask, long ticks, boolean async) {
        if (async) {
            return Schedulers.getAsyncScheduler().runTimer(tickTask, ticks, ticks);
        }

        return Schedulers.getGlobalScheduler().runTimer(tickTask, ticks, ticks);
    }

    private void cancelTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    protected abstract void onFinish();
}
