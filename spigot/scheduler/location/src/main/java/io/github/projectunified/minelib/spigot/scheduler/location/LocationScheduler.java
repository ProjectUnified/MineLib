package io.github.projectunified.minelib.spigot.scheduler.location;

import io.github.projectunified.minelib.scheduler.Scheduler;
import io.github.projectunified.minelib.spigot.scheduler.common.SchedulerUtils;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * A {@link Scheduler} that schedules tasks for a {@link Location}
 */
public interface LocationScheduler extends Scheduler {
    /**
     * Get the {@link LocationScheduler} for the given {@link Plugin} and {@link Location}
     *
     * @param plugin   the plugin
     * @param location the location
     * @return the scheduler
     */
    static LocationScheduler get(Plugin plugin, Location location) {
        return SchedulerUtils.hasRegionSchedulers()
                ? new FoliaLocationScheduler(plugin, location)
                : new BukkitLocationScheduler(plugin);
    }

    /**
     * Get the {@link LocationScheduler} for the given {@link Location} and the plugin providing this interface
     *
     * @param location the location
     * @return the scheduler
     */
    static LocationScheduler get(Location location) {
        return get(JavaPlugin.getProvidingPlugin(LocationScheduler.class), location);
    }
}
