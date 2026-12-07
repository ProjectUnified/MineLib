package io.github.projectunified.minelib.spigot.plugin.postenable;

import org.bukkit.Bukkit;

class BukkitPostEnableListener {
    BukkitPostEnableListener(PostEnableComponent component) {
        Bukkit.getScheduler().runTask(component.plugin, component::call);
    }
}
