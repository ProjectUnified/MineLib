package io.github.projectunified.minelib.spigot.scheduler.canceller;

import io.github.projectunified.minelib.spigot.platform.Platform;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * An interface for cancelling tasks
 */
public interface TaskCanceller {
    /**
     * Get the {@link TaskCanceller} for the given plugin
     *
     * @param plugin the plugin
     * @return the {@link TaskCanceller}
     */
    static TaskCanceller get(Plugin plugin) {
        return Platform.FOLIA.isPlatform() ? new FoliaTaskCanceller(plugin) : new BukkitTaskCanceller(plugin);
    }

    /**
     * Get the {@link TaskCanceller} for the plugin providing this interface
     *
     * @return the {@link TaskCanceller}
     */
    static TaskCanceller get() {
        return get(JavaPlugin.getProvidingPlugin(TaskCanceller.class));
    }

    /**
     * Cancel all tasks
     */
    void cancelAll();
}
