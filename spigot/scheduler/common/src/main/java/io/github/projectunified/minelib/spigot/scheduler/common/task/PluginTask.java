package io.github.projectunified.minelib.spigot.scheduler.common.task;

import io.github.projectunified.minelib.scheduler.Task;
import org.bukkit.plugin.Plugin;

/**
 * A {@link Task} that knows the plugin owning it.
 */
public interface PluginTask extends Task {
    /**
     * Get the plugin that owns the task
     *
     * @return the plugin
     */
    Plugin getPlugin();
}
