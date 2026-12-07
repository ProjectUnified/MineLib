package io.github.projectunified.minelib.spigot.scheduler.base;

import io.github.projectunified.minelib.scheduler.Scheduler;
import io.github.projectunified.minelib.scheduler.Task;
import io.github.projectunified.minelib.spigot.scheduler.common.task.FoliaTask;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.plugin.Plugin;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A {@link Scheduler} backed by Folia. The actual scheduling calls are provided as functions.
 */
public class FoliaScheduler implements Scheduler {
    protected final Plugin plugin;
    private final Schedule schedule;
    private final ScheduleLater scheduleLater;
    private final ScheduleTimer scheduleTimer;

    /**
     * Create a new scheduler
     *
     * @param plugin        the plugin
     * @param schedule      runs a task
     * @param scheduleLater runs a task later
     * @param scheduleTimer runs a task repeatedly
     */
    public FoliaScheduler(Plugin plugin, Schedule schedule, ScheduleLater scheduleLater, ScheduleTimer scheduleTimer) {
        this.plugin = plugin;
        this.schedule = schedule;
        this.scheduleLater = scheduleLater;
        this.scheduleTimer = scheduleTimer;
    }

    @Override
    public Task run(Runnable runnable) {
        return new FoliaTask(schedule.apply(FoliaTask.wrapRunnable(runnable)));
    }

    @Override
    public Task runLater(Runnable runnable, long delay) {
        return new FoliaTask(scheduleLater.apply(FoliaTask.wrapRunnable(runnable), FoliaTask.normalizedTicks(delay)));
    }

    @Override
    public Task runTimer(BooleanSupplier runnable, long delay, long period) {
        return new FoliaTask(scheduleTimer.apply(
                FoliaTask.wrapRunnable(runnable),
                FoliaTask.normalizedTicks(delay),
                FoliaTask.normalizedTicks(period)
        ));
    }

    /**
     * Runs a task
     */
    @FunctionalInterface
    public interface Schedule {
        ScheduledTask apply(Consumer<ScheduledTask> task);
    }

    /**
     * Runs a task later
     */
    @FunctionalInterface
    public interface ScheduleLater {
        ScheduledTask apply(Consumer<ScheduledTask> task, long delay);
    }

    /**
     * Runs a task repeatedly
     */
    @FunctionalInterface
    public interface ScheduleTimer {
        ScheduledTask apply(Consumer<ScheduledTask> task, long delay, long period);
    }
}
