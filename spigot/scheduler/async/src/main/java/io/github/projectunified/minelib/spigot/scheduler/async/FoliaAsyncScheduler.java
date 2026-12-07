package io.github.projectunified.minelib.spigot.scheduler.async;

import io.github.projectunified.minelib.scheduler.Task;
import io.github.projectunified.minelib.spigot.scheduler.base.FoliaScheduler;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

class FoliaAsyncScheduler extends FoliaScheduler implements AsyncScheduler {
    FoliaAsyncScheduler(Plugin plugin) {
        super(plugin,
                task -> Bukkit.getAsyncScheduler().runNow(plugin, task),
                (task, delay) -> Bukkit.getAsyncScheduler().runDelayed(plugin, task, toMillis(delay), TimeUnit.MILLISECONDS),
                (task, delay, period) -> Bukkit.getAsyncScheduler().runAtFixedRate(plugin, task, toMillis(delay), toMillis(period), TimeUnit.MILLISECONDS));
    }

    private static long toMillis(long ticks) {
        return ticks * 50;
    }

    private static long toTicks(long time, TimeUnit unit) {
        return unit.toMillis(time) / 50;
    }

    @Override
    public Task runLater(Runnable runnable, long delay, TimeUnit unit) {
        return runLater(runnable, toTicks(delay, unit));
    }

    @Override
    public Task runTimer(BooleanSupplier runnable, long delay, long period, TimeUnit unit) {
        return runTimer(runnable, toTicks(delay, unit), toTicks(period, unit));
    }
}
