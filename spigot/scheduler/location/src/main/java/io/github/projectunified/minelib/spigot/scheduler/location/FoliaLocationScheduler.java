package io.github.projectunified.minelib.spigot.scheduler.location;

import io.github.projectunified.minelib.spigot.scheduler.base.FoliaScheduler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

class FoliaLocationScheduler extends FoliaScheduler implements LocationScheduler {
    FoliaLocationScheduler(Plugin plugin, Location location) {
        super(plugin,
                task -> Bukkit.getRegionScheduler().run(plugin, location, task),
                (task, delay) -> Bukkit.getRegionScheduler().runDelayed(plugin, location, task, delay),
                (task, delay, period) -> Bukkit.getRegionScheduler().runAtFixedRate(plugin, location, task, delay, period));
    }
}
