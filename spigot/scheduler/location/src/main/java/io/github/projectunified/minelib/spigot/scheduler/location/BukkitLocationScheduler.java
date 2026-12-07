package io.github.projectunified.minelib.spigot.scheduler.location;

import io.github.projectunified.minelib.scheduler.Task;
import io.github.projectunified.minelib.spigot.scheduler.common.task.BukkitTask;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.function.BooleanSupplier;

class BukkitLocationScheduler implements LocationScheduler {
    private final Plugin plugin;

    BukkitLocationScheduler(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Task run(Runnable runnable) {
        return new BukkitTask(
                Bukkit.getScheduler().runTask(plugin, runnable)
        );
    }

    @Override
    public Task runLater(Runnable runnable, long delay) {
        return new BukkitTask(
                Bukkit.getScheduler().runTaskLater(plugin, runnable, delay)
        );
    }

    @Override
    public Task runTimer(BooleanSupplier runnable, long delay, long period) {
        return new BukkitTask(
                BukkitTask.wrapRunnable(runnable).runTaskTimer(plugin, delay, period)
        );
    }
}
