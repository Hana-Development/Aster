package org.hanayori.aster.schedule;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;

public interface Scheduler {

    boolean isCurrentThread();

    <R> CompletableFuture<R> schedule(Callable<R> callable);

    default CompletableFuture<Void> run(Runnable task) {
        return this.schedule(() -> {
            task.run();
            return null;
        });
    }

    @Nullable ScheduledTask runLater(Runnable task, long delay);

    @Nullable ScheduledTask runTimer(Runnable task, long delay, long interval);
}
