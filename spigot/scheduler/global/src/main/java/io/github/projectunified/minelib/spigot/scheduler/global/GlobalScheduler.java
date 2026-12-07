package io.github.projectunified.minelib.spigot.scheduler.global;

import io.github.projectunified.minelib.scheduler.Scheduler;
import io.github.projectunified.minelib.spigot.scheduler.common.SchedulerUtils;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * A {@link Scheduler} that can run tasks globally
 */
public interface GlobalScheduler extends Scheduler {
    /**
     * Get the {@link GlobalScheduler} for the given plugin
     *
     * @param plugin the plugin
     * @return the scheduler
     */
    static GlobalScheduler get(Plugin plugin) {
        return SchedulerUtils.hasRegionSchedulers() ? new FoliaGlobalScheduler(plugin) : new BukkitGlobalScheduler(plugin);
    }

    /**
     * Get the {@link GlobalScheduler} for the plugin providing this interface
     *
     * @return the scheduler
     */
    static GlobalScheduler get() {
        return get(JavaPlugin.getProvidingPlugin(GlobalScheduler.class));
    }
}
