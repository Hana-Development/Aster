package org.hanayori.aster.schedule;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

@UtilityClass
public class Schedulers {

    private final Scheduler GLOBAL = new GlobalScheduler();
    private final Scheduler ASYNC = new AsyncScheduler();

    public Scheduler getGlobalScheduler() {
        return GLOBAL;
    }

    public Scheduler getAsyncScheduler() {
        return ASYNC;
    }

    public Scheduler getEntityScheduler(Entity entity) {
        return getEntityScheduler(entity, null);
    }

    public Scheduler getEntityScheduler(Entity entity, @Nullable Runnable retired) {
        return new EntityScheduler(entity, retired);
    }

    public Scheduler getLocationScheduler(Location location) {
        return getChunkScheduler(location.getWorld(), location.getBlockX() >> 4, location.getBlockZ() >> 4);
    }

    public Scheduler getChunkScheduler(World world, int chunkX, int chunkZ) {
        return new RegionScheduler(world, chunkX, chunkZ);
    }

    public void cancelAll() {
        Bukkit.getGlobalRegionScheduler().cancelTasks(plugin());
        Bukkit.getAsyncScheduler().cancelTasks(plugin());
    }

    private JavaPlugin plugin() {
        try {
            return JavaPlugin.getProvidingPlugin(Schedulers.class);
        } catch (IllegalArgumentException e) {
            // not loaded by a plugin classloader (tests): use the plugin registered as Aster
            if (Bukkit.getPluginManager().getPlugin("Aster") instanceof JavaPlugin aster) {
                return aster;
            }
            throw e;
        }
    }

    private <R> void complete(CompletableFuture<R> future, Callable<R> callable) {
        try {
            future.complete(callable.call());
        } catch (RuntimeException | Error e) {
            future.completeExceptionally(e);
            throw e;
        } catch (Exception e) {
            future.completeExceptionally(e);
            throw new CompletionException(e);
        }
    }

    private static final class GlobalScheduler implements Scheduler {

        @Override
        public boolean isCurrentThread() {
            return Bukkit.isGlobalTickThread();
        }

        @Override
        public <R> CompletableFuture<R> schedule(Callable<R> callable) {
            CompletableFuture<R> future = new CompletableFuture<>();
            Bukkit.getGlobalRegionScheduler().run(plugin(), t -> complete(future, callable));
            return future;
        }

        @Override
        public ScheduledTask runLater(Runnable task, long delay) {
            return Bukkit.getGlobalRegionScheduler().runDelayed(plugin(), t -> task.run(), Math.max(1L, delay));
        }

        @Override
        public ScheduledTask runTimer(Runnable task, long delay, long interval) {
            return Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin(), t -> task.run(), Math.max(1L, delay), Math.max(1L, interval));
        }
    }

    private static final class AsyncScheduler implements Scheduler {

        @Override
        public boolean isCurrentThread() {
            return !Bukkit.isPrimaryThread();
        }

        @Override
        public <R> CompletableFuture<R> schedule(Callable<R> callable) {
            CompletableFuture<R> future = new CompletableFuture<>();
            Bukkit.getAsyncScheduler().runNow(plugin(), t -> complete(future, callable));
            return future;
        }

        @Override
        public ScheduledTask runLater(Runnable task, long delay) {
            return Bukkit.getAsyncScheduler().runDelayed(plugin(), t -> task.run(), Math.max(0L, delay) * 50L, TimeUnit.MILLISECONDS);
        }

        @Override
        public ScheduledTask runTimer(Runnable task, long delay, long interval) {
            return Bukkit.getAsyncScheduler().runAtFixedRate(plugin(), t -> task.run(),
                Math.max(0L, delay) * 50L, Math.max(1L, interval) * 50L, TimeUnit.MILLISECONDS);
        }
    }

    private record EntityScheduler(Entity entity, @Nullable Runnable retired) implements Scheduler {

        @Override
        public boolean isCurrentThread() {
            return Bukkit.isOwnedByCurrentRegion(this.entity);
        }

        @Override
        public <R> CompletableFuture<R> schedule(Callable<R> callable) {
            CompletableFuture<R> future = new CompletableFuture<>();
            Runnable onRetired = () -> {
                if (this.retired != null) {
                    this.retired.run();
                }
                future.cancel(false);
            };
            if (this.entity.getScheduler().run(plugin(), t -> complete(future, callable), onRetired) == null) {
                future.cancel(false);
            }
            return future;
        }

        @Override
        public @Nullable ScheduledTask runLater(Runnable task, long delay) {
            return this.entity.getScheduler().runDelayed(plugin(), t -> task.run(), this.retired, Math.max(1L, delay));
        }

        @Override
        public @Nullable ScheduledTask runTimer(Runnable task, long delay, long interval) {
            return this.entity.getScheduler().runAtFixedRate(plugin(), t -> task.run(), this.retired, Math.max(1L, delay), Math.max(1L, interval));
        }
    }

    private record RegionScheduler(World world, int chunkX, int chunkZ) implements Scheduler {

        @Override
        public boolean isCurrentThread() {
            return Bukkit.isOwnedByCurrentRegion(this.world, this.chunkX, this.chunkZ);
        }

        @Override
        public <R> CompletableFuture<R> schedule(Callable<R> callable) {
            CompletableFuture<R> future = new CompletableFuture<>();
            Bukkit.getRegionScheduler().run(plugin(), this.world, this.chunkX, this.chunkZ, t -> complete(future, callable));
            return future;
        }

        @Override
        public ScheduledTask runLater(Runnable task, long delay) {
            return Bukkit.getRegionScheduler().runDelayed(plugin(), this.world, this.chunkX, this.chunkZ, t -> task.run(), Math.max(1L, delay));
        }

        @Override
        public ScheduledTask runTimer(Runnable task, long delay, long interval) {
            return Bukkit.getRegionScheduler().runAtFixedRate(plugin(), this.world, this.chunkX, this.chunkZ, t -> task.run(), Math.max(1L, delay), Math.max(1L, interval));
        }
    }
}
