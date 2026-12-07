package io.github.projectunified.minelib.spigot.scheduler.entity;

import io.github.projectunified.minelib.scheduler.Task;
import io.github.projectunified.minelib.spigot.scheduler.common.task.FoliaTask;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.function.BooleanSupplier;

import static io.github.projectunified.minelib.spigot.scheduler.common.task.FoliaTask.normalizedTicks;
import static io.github.projectunified.minelib.spigot.scheduler.common.task.FoliaTask.wrapRunnable;

class FoliaEntityScheduler implements EntityScheduler {
    private final Plugin plugin;
    private final Entity entity;

    FoliaEntityScheduler(Plugin plugin, Entity entity) {
        this.plugin = plugin;
        this.entity = entity;
    }

    @Override
    public Task run(Runnable runnable, Runnable retired) {
        if (EntityScheduler.isEntityValid(entity)) {
            ScheduledTask scheduledTask = entity.getScheduler().run(plugin, wrapRunnable(runnable), retired);
            if (scheduledTask != null) {
                return new FoliaTask(scheduledTask);
            }
        }
        return new FoliaTask(Bukkit.getGlobalRegionScheduler().run(plugin, wrapRunnable(retired)));
    }

    @Override
    public Task runLater(Runnable runnable, Runnable retired, long delay) {
        long ticks = normalizedTicks(delay);
        if (EntityScheduler.isEntityValid(entity)) {
            ScheduledTask scheduledTask = entity.getScheduler().runDelayed(plugin, wrapRunnable(runnable), retired, ticks);
            if (scheduledTask != null) {
                return new FoliaTask(scheduledTask);
            }
        }
        return new FoliaTask(Bukkit.getGlobalRegionScheduler().runDelayed(plugin, wrapRunnable(retired), ticks));
    }

    @Override
    public Task runTimer(BooleanSupplier runnable, Runnable retired, long delay, long period) {
        long initialDelay = normalizedTicks(delay);
        long periodTicks = normalizedTicks(period);
        if (EntityScheduler.isEntityValid(entity)) {
            ScheduledTask scheduledTask = entity.getScheduler().runAtFixedRate(plugin, wrapRunnable(runnable), retired, initialDelay, periodTicks);
            if (scheduledTask != null) {
                return new FoliaTask(scheduledTask);
            }
        }
        return new FoliaTask(Bukkit.getGlobalRegionScheduler().runDelayed(plugin, wrapRunnable(retired), initialDelay));
    }
}
