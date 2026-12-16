package org.hanayori.aster;

import lombok.experimental.UtilityClass;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.component.ComponentContainer;
import org.hanayori.aster.plugin.Plugin;
import org.hanayori.aster.schedule.Schedulers;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Drives the lifecycle of every Aster plugin and holds their component containers. Called by
 * {@link Plugin}; plugins don't call it themselves.
 */
@UtilityClass
public class AsterLoader {

    private final Map<org.bukkit.plugin.Plugin, ComponentContainer> containers = new ConcurrentHashMap<>();
    private final Set<org.bukkit.plugin.Plugin> disabling = ConcurrentHashMap.newKeySet();
    private ComponentContainer root;

    /**
     * Runs on plugin load.
     *
     * @param plugin the loading plugin
     * @throws IllegalStateException if the plugin shades Aster instead of depending on the Aster plugin
     */
    public void load(Plugin plugin) {
        if (plugin.getClass().getClassLoader() == AsterLoader.class.getClassLoader() && !plugin.getName().equals("Aster")) {
            throw new IllegalStateException(plugin.getName() + " shades Aster, depend on aster-* as compileOnly and install the Aster plugin instead");
        }
        plugin.onInitial();
    }

    /**
     * Creates the plugin's container, starts it and calls the plugin's enable hooks.
     *
     * @param plugin the enabling plugin
     */
    public void enable(Plugin plugin) {
        boolean isAster = plugin.getClass().getClassLoader() == AsterLoader.class.getClassLoader();

        ComponentContainer container = new ComponentContainer(plugin, isAster ? null : root);
        if (isAster) {
            root = container;
        }
        plugin.setContainer(container);
        containers.put(plugin, container);
        plugin.setEnabling(true);
        try {
            plugin.onPreEnable();
            if (!plugin.isClosed()) {
                container.start();
            }
            if (!plugin.isClosed()) {
                plugin.onPluginEnable();
            }
        } catch (RuntimeException e) {
            try {
                container.stop();
            } finally {
                containers.remove(plugin);
            }
            throw e;
        } finally {
            plugin.setEnabling(false);
        }
        if (plugin.isClosed()) {
            plugin.getServer().getPluginManager().disablePlugin(plugin);
        }
    }

    /**
     * Calls the plugin's disable hook and stops its container. Disabling Aster itself stops every container.
     *
     * @param plugin the disabling plugin
     */
    public void disable(Plugin plugin) {
        ComponentContainer container = containers.get(plugin);
        if (container == null || !disabling.add(plugin)) {
            return;
        }

        try {
            if (container == root) {
                containers.forEach((child, childContainer) -> {
                    if (childContainer != root) {
                        try {
                            childContainer.stop();
                        } finally {
                            containers.remove(child);
                        }
                    }
                });
            }

            try {
                plugin.onPluginDisable();
            } finally {
                plugin.closeBound();
                container.stop();
            }
        } finally {
            containers.remove(plugin);
            disabling.remove(plugin);
            if (container == root) {
                containers.clear();
                Schedulers.cancelAll();
                root = null;
            }
        }
    }

    /**
     * @param plugin an enabled Aster plugin
     * @return the plugin's container
     * @throws IllegalStateException if the plugin is not an Aster plugin
     */
    public ComponentContainer getContainer(org.bukkit.plugin.Plugin plugin) {
        ComponentContainer container = containers.get(plugin);
        if (container == null) {
            throw new IllegalStateException(plugin.getName() + " is not an Aster plugin, its main class must extend "
                + "org.hanayori.aster.plugin.Plugin");
        }
        return container;
    }

    /**
     * @param type a class from an Aster plugin's jar
     * @return the Aster plugin whose jar provides {@code type}
     * @throws IllegalStateException if that plugin is not an Aster plugin
     */
    public JavaPlugin getPlugin(Class<?> type) {
        JavaPlugin plugin = JavaPlugin.getProvidingPlugin(type);
        getContainer(plugin);
        return plugin;
    }
}
