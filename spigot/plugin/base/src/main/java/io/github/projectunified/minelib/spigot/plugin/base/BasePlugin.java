package io.github.projectunified.minelib.spigot.plugin.base;

import io.github.projectunified.minelib.di.DependencyInjector;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Base plugin class that provides a simple way to manage components
 */
public class BasePlugin extends JavaPlugin implements Loadable {
    private final DependencyInjector injector;

    /**
     * Create a new plugin instance
     */
    public BasePlugin() {
        this.injector = new DependencyInjector(getComponents());
    }

    /**
     * Get the components that should be managed by the plugin.
     * Plugins should override this method to provide their own components.
     *
     * @return a list of components
     */
    protected List<Object> getComponents() {
        return Collections.emptyList();
    }

    /**
     * Get all components that are the instances of the given type
     *
     * @param type the class of the component
     * @param <T>  the type
     * @return the components
     */
    public final <T> List<T> getAll(Class<T> type) {
        return injector.getAll(type);
    }

    /**
     * Get a component by its class.
     *
     * @param type the class of the component
     * @param <T>  the type of the component
     * @return the component
     */
    public final <T> T get(Class<T> type) {
        return injector.get(type);
    }

    /**
     * Call a consumer for each component of a given type.
     *
     * @param type     the class of the component
     * @param consumer the consumer to call
     * @param reverse  whether to iterate in reverse order
     * @param <T>      the type of the component
     */
    public final <T> void call(Class<T> type, Consumer<T> consumer, boolean reverse) {
        injector.call(type, consumer, reverse);
    }

    /**
     * Call a consumer for each component of a given type.
     *
     * @param type     the class of the component
     * @param consumer the consumer to call
     * @param <T>      the type of the component
     */
    public final <T> void call(Class<T> type, Consumer<T> consumer) {
        injector.call(type, consumer);
    }

    @Override
    public final void onLoad() {
        this.call(Loadable.class, Loadable::load);
        this.load();
    }

    @Override
    public final void onEnable() {
        this.call(Loadable.class, Loadable::enable);
        PluginManager pluginManager = getServer().getPluginManager();
        for (Listener listener : injector.getAll(Listener.class)) {
            pluginManager.registerEvents(listener, this);
        }
        this.enable();
    }

    @Override
    public final void onDisable() {
        for (Listener listener : injector.getAll(Listener.class)) {
            HandlerList.unregisterAll(listener);
        }
        this.call(Loadable.class, Loadable::disable, true);
        this.disable();
        injector.clear();
    }
}
