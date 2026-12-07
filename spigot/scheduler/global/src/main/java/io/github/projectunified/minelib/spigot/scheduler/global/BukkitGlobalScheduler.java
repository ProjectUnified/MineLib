package io.github.projectunified.minelib.spigot.scheduler.global;

import io.github.projectunified.minelib.spigot.scheduler.base.BukkitTaskScheduler;
import org.bukkit.plugin.Plugin;

class BukkitGlobalScheduler extends BukkitTaskScheduler implements GlobalScheduler {
    BukkitGlobalScheduler(Plugin plugin) {
        super(plugin, false);
    }
}
