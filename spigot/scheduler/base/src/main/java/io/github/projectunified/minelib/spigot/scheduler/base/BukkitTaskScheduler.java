package io.github.projectunified.minelib.spigot.scheduler.base;

import io.github.projectunified.minelib.scheduler.Scheduler;
import io.github.projectunified.minelib.scheduler.Task;
import io.github.projectunified.minelib.spigot.scheduler.common.task.BukkitTask;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.function.BooleanSupplier;

/**
 * A {@link Scheduler} backed by the Bukkit scheduler.
 * Subclasses only add the scheduler type interface.
 */
public class BukkitTaskScheduler implements Scheduler {
    protected final Plugin plugin;
    private final boolean async;

    /**
     * Create a new scheduler
     *
     * @param plugin the plugin
     * @param async  whether the tasks run asynchronously
     */
    public BukkitTaskScheduler(Plugin plugin, boolean async) {
        this.plugin = plugin;
        this.async = async;
    }

    @Override
    public Task run(Runnable runnable) {
        return new BukkitTask(async
                ? Bukkit.getScheduler().runTaskAsynchronously(plugin, runnable)
                : Bukkit.getScheduler().runTask(plugin, runnable));
    }

    @Override
    public Task runLater(Runnable runnable, long delay) {
        long ticks = normalizedTicks(delay);
        return new BukkitTask(async
                ? Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, runnable, ticks)
                : Bukkit.getScheduler().runTaskLater(plugin, runnable, ticks));
    }

    @Override
    public Task runTimer(BooleanSupplier runnable, long delay, long period) {
        long initialDelay = normalizedTicks(delay);
        long periodTicks = normalizedTicks(period);
        BukkitRunnable task = BukkitTask.wrapRunnable(runnable);
        return new BukkitTask(async
                ? task.runTaskTimerAsynchronously(plugin, initialDelay, periodTicks)
                : task.runTaskTimer(plugin, initialDelay, periodTicks));
    }

    private static long normalizedTicks(long ticks) {
        return Math.max(1, ticks);
    }
}
