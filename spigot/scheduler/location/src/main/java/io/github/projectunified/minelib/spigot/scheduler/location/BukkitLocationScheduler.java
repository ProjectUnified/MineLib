package io.github.projectunified.minelib.spigot.scheduler.location;

import io.github.projectunified.minelib.spigot.scheduler.base.BukkitTaskScheduler;
import org.bukkit.plugin.Plugin;

class BukkitLocationScheduler extends BukkitTaskScheduler implements LocationScheduler {
    BukkitLocationScheduler(Plugin plugin) {
        super(plugin, false);
    }
}
