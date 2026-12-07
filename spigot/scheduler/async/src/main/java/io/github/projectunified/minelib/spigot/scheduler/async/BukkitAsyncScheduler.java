package io.github.projectunified.minelib.spigot.scheduler.async;

import io.github.projectunified.minelib.scheduler.Task;
import io.github.projectunified.minelib.spigot.scheduler.base.BukkitTaskScheduler;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

class BukkitAsyncScheduler extends BukkitTaskScheduler implements AsyncScheduler {
    BukkitAsyncScheduler(Plugin plugin) {
        super(plugin, true);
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
