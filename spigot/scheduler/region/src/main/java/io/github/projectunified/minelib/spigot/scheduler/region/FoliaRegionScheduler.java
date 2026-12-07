package io.github.projectunified.minelib.spigot.scheduler.region;

import io.github.projectunified.minelib.spigot.scheduler.base.FoliaScheduler;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

class FoliaRegionScheduler extends FoliaScheduler implements RegionScheduler {
    FoliaRegionScheduler(Plugin plugin, World world, int chunkX, int chunkZ) {
        super(plugin,
                task -> Bukkit.getRegionScheduler().run(plugin, world, chunkX, chunkZ, task),
                (task, delay) -> Bukkit.getRegionScheduler().runDelayed(plugin, world, chunkX, chunkZ, task, delay),
                (task, delay, period) -> Bukkit.getRegionScheduler().runAtFixedRate(plugin, world, chunkX, chunkZ, task, delay, period));
    }
}
