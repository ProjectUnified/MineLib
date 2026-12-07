package io.github.projectunified.minelib.spigot.scheduler.region;

import io.github.projectunified.minelib.spigot.scheduler.base.BukkitTaskScheduler;
import org.bukkit.plugin.Plugin;

class BukkitRegionScheduler extends BukkitTaskScheduler implements RegionScheduler {
    BukkitRegionScheduler(Plugin plugin) {
        super(plugin, false);
    }
}
