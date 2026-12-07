package io.github.projectunified.minelib.spigot.scheduler.global;

import io.github.projectunified.minelib.spigot.scheduler.base.FoliaScheduler;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

class FoliaGlobalScheduler extends FoliaScheduler implements GlobalScheduler {
    FoliaGlobalScheduler(Plugin plugin) {
        super(plugin,
                task -> Bukkit.getGlobalRegionScheduler().run(plugin, task),
                (task, delay) -> Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task, delay),
                (task, delay, period) -> Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task, delay, period));
    }
}
