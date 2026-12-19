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

    /**
     * Runs the task immediately if the caller is already on this scheduler's thread, otherwise schedules it like
     * {@link #run(Runnable)}. A task that runs immediately throws to the caller.
     */
    default CompletableFuture<Void> execute(Runnable task) {
        if (!this.isCurrentThread()) {
            return this.run(task);
        }
        task.run();
        return CompletableFuture.completedFuture(null);
    }

    @Nullable ScheduledTask runLater(Runnable task, long delay);

    @Nullable ScheduledTask runTimer(Runnable task, long delay, long interval);
}
