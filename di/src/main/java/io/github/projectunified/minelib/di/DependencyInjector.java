package io.github.projectunified.minelib.di;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * A simple dependency injector that stores components and resolves them by their type.
 */
public class DependencyInjector {
    private final List<Object> components;
    private final Map<Class<?>, List<Object>> lookupMap = new ConcurrentHashMap<>();

    /**
     * Create a new injector
     *
     * @param components the components to be managed
     */
    public DependencyInjector(List<Object> components) {
        this.components = components == null ? Collections.emptyList() : components;
    }

    private List<Object> getComponents(Class<?> type) {
        return lookupMap.computeIfAbsent(
                type,
                t -> components.stream().filter(t::isInstance).map(t::cast).collect(Collectors.toList())
        );
    }

    /**
     * Get all components that are instances of the given type
     *
     * @param type the class of the component
     * @param <T>  the type
     * @return the components
     */
    @SuppressWarnings("unchecked")
    public <T> List<T> getAll(Class<T> type) {
        return (List<T>) getComponents(type);
    }

    /**
     * Get the first component that is an instance of the given type
     *
     * @param type the class of the component
     * @param <T>  the type
     * @return the component
     * @throws IllegalArgumentException if no component of the given type is found
     */
    public <T> T get(Class<T> type) {
        List<Object> components = getComponents(type);
        if (components.isEmpty()) {
            throw new IllegalArgumentException("No component of type " + type.getName() + " found");
        }
        return type.cast(components.get(0));
    }

    /**
     * Call a consumer for each component of the given type
     *
     * @param type     the class of the component
     * @param consumer the consumer to call
     * @param reverse  whether to iterate in reverse order
     * @param <T>      the type of the component
     */
    public <T> void call(Class<T> type, Consumer<T> consumer, boolean reverse) {
        List<T> components = getAll(type);
        if (components.isEmpty()) return;

        int size = components.size();
        int index, step;
        if (reverse) {
            index = size - 1;
            step = -1;
        } else {
            index = 0;
            step = 1;
        }

        while (index >= 0 && index < size) {
            T component = components.get(index);
            consumer.accept(component);
            index += step;
        }
    }

    /**
     * Call a consumer for each component of the given type
     *
     * @param type     the class of the component
     * @param consumer the consumer to call
     * @param <T>      the type of the component
     */
    public <T> void call(Class<T> type, Consumer<T> consumer) {
        call(type, consumer, false);
    }

    /**
     * Clear the type lookup cache
     */
    public void clear() {
        lookupMap.clear();
    }
}
