package io.github.projectunified.minelib.spigot.scheduler.common;

import io.github.projectunified.minelib.scheduler.Task;
import io.github.projectunified.minelib.spigot.scheduler.common.task.BukkitTask;
import io.github.projectunified.minelib.spigot.scheduler.common.task.FoliaTask;
import org.bukkit.plugin.Plugin;

/**
 * Utilities for {@link Task}
 */
public final class TaskUtils {
    private TaskUtils() {
        // EMPTY
    }

    /**
     * Get the plugin that owns the task
     *
     * @param task the task
     * @return the plugin
     * @throws IllegalArgumentException if the task type is not supported
     */
    public static Plugin getPlugin(Task task) {
        if (task instanceof BukkitTask) {
            return ((BukkitTask) task).getPlugin();
        }
        if (task instanceof FoliaTask) {
            return ((FoliaTask) task).getPlugin();
        }
        throw new IllegalArgumentException("Unsupported task type: " + task.getClass().getName());
    }
}
