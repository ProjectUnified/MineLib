package io.github.projectunified.minelib.spigot.scheduler.canceller;

import io.github.projectunified.minelib.spigot.scheduler.common.SchedulerUtils;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Cancels all tasks owned by a plugin
 */
public class TaskCanceller {
    private final Plugin plugin;

    private TaskCanceller(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Get the {@link TaskCanceller} for the given plugin
     *
     * @param plugin the plugin
     * @return the {@link TaskCanceller}
     */
    public static TaskCanceller get(Plugin plugin) {
        return new TaskCanceller(plugin);
    }

    /**
     * Get the {@link TaskCanceller} for the plugin providing this class
     *
     * @return the {@link TaskCanceller}
     */
    public static TaskCanceller get() {
        return get(JavaPlugin.getProvidingPlugin(TaskCanceller.class));
    }

    /**
     * Cancel all tasks
     */
    public void cancelAll() {
        if (SchedulerUtils.hasRegionSchedulers()) {
            Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
            Bukkit.getAsyncScheduler().cancelTasks(plugin);
        } else {
            Bukkit.getScheduler().cancelTasks(plugin);
        }
    }
}
