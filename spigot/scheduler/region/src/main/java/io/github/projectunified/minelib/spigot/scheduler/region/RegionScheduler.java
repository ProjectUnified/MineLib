package io.github.projectunified.minelib.spigot.scheduler.region;

import io.github.projectunified.minelib.scheduler.Scheduler;
import io.github.projectunified.minelib.spigot.scheduler.common.SchedulerUtils;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

/**
 * A {@link Scheduler} that schedules tasks for a region
 */
public interface RegionScheduler extends Scheduler {
    /**
     * Get the {@link RegionScheduler} for the given {@link Plugin}, {@link World}, and chunk coordinates
     *
     * @param plugin the plugin
     * @param world  the world
     * @param chunkX the X coordinate of the chunk
     * @param chunkZ the Z coordinate of the chunk
     * @return the scheduler
     */
    static RegionScheduler get(Plugin plugin, World world, int chunkX, int chunkZ) {
        return SchedulerUtils.hasRegionSchedulers()
                ? new FoliaRegionScheduler(plugin, world, chunkX, chunkZ)
                : new BukkitRegionScheduler(plugin);
    }

    /**
     * Get the {@link RegionScheduler} for the given {@link World} and chunk coordinates and the plugin providing this interface
     *
     * @param world  the world
     * @param chunkX the X coordinate of the chunk
     * @param chunkZ the Z coordinate of the chunk
     * @return the scheduler
     */
    static RegionScheduler get(World world, int chunkX, int chunkZ) {
        return get(JavaPlugin.getProvidingPlugin(RegionScheduler.class), world, chunkX, chunkZ);
    }

    /**
     * Get the {@link RegionScheduler} for the given {@link Plugin} and {@link Chunk}
     *
     * @param plugin the plugin
     * @param chunk  the chunk
     * @return the scheduler
     */
    static RegionScheduler get(Plugin plugin, Chunk chunk) {
        return get(plugin, chunk.getWorld(), chunk.getX(), chunk.getZ());
    }

    /**
     * Get the {@link RegionScheduler} for the given {@link Chunk} and the plugin providing this interface
     *
     * @param chunk the chunk
     * @return the scheduler
     */
    static RegionScheduler get(Chunk chunk) {
        return get(JavaPlugin.getProvidingPlugin(RegionScheduler.class), chunk);
    }

    /**
     * A key for a {@link RegionScheduler}
     */
    class Key {
        public final Plugin plugin;
        public final World world;
        public final int chunkX;
        public final int chunkZ;

        public Key(Plugin plugin, World world, int chunkX, int chunkZ) {
            this.plugin = plugin;
            this.world = world;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Key key = (Key) o;
            return chunkX == key.chunkX && chunkZ == key.chunkZ && Objects.equals(plugin, key.plugin) && Objects.equals(world, key.world);
        }

        @Override
        public int hashCode() {
            return Objects.hash(plugin, world, chunkX, chunkZ);
        }
    }
}
