package org.hanayori.aster.plugin;

import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.AsterLoader;
import org.hanayori.aster.component.ComponentContainer;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.logging.Level;

/**
 * Base class of every Aster plugin: set it (your subclass) as {@code main} in your plugin yml.
 */
public abstract class Plugin extends JavaPlugin implements AutoCloseable {

    private final Deque<AutoCloseable> bound = new ArrayDeque<>();

    @Getter
    private ComponentContainer container;

    @Getter
    private boolean closed;

    private boolean enabling;

    @Override
    public final void onLoad() {
        AsterLoader.load(this);
    }

    @Override
    public final void onEnable() {
        AsterLoader.enable(this);
    }

    @Override
    public final void onDisable() {
        AsterLoader.disable(this);
    }

    /**
     * Called when the server loads the plugin, before any plugin enables.
     */
    public void onInitial() {
    }

    /**
     * Called on enable, before the plugin's components are created. {@code @Inject} fields are still {@code null}
     * here, they are filled right before {@link #onPluginEnable()}. {@link #close()} here stops the plugin enabling.
     */
    public void onPreEnable() {
    }

    /**
     * Called once the plugin's components are created and its {@code @Inject} fields filled.
     */
    public void onPluginEnable() {
    }

    /**
     * Called on disable, while the plugin's components are still alive.
     */
    public void onPluginDisable() {
    }

    /**
     * Shortcut for {@code getContainer().get(type)}.
     *
     * @param type the requested type
     * @param <T>  the requested type
     * @return the component assignable to {@code type}
     */
    public <T> T get(Class<T> type) {
        return this.container.get(type);
    }

    /**
     * Closes {@code closeable} when the plugin disables, after {@link #onPluginDisable()}, in reverse bind order.
     */
    public <T extends AutoCloseable> T bind(T closeable) {
        synchronized (this.bound) {
            this.bound.push(closeable);
        }
        return closeable;
    }

    /**
     * Disables the plugin. Called while the plugin is enabling (from {@link #onPreEnable()}, a component or
     * {@link #onPluginEnable()}), it stops the plugin enabling and disables it once Aster is done starting it.
     */
    @Override
    public void close() {
        if (this.closed) {
            return;
        }
        this.closed = true;
        if (!this.enabling && this.isEnabled()) {
            this.getServer().getPluginManager().disablePlugin(this);
        }
    }

    @ApiStatus.Internal
    public final void setEnabling(boolean enabling) {
        this.enabling = enabling;
    }

    @ApiStatus.Internal
    public final void setContainer(ComponentContainer container) {
        this.container = container;
    }

    @ApiStatus.Internal
    public final void closeBound() {
        this.closed = true;
        synchronized (this.bound) {
            while (!this.bound.isEmpty()) {
                AutoCloseable closeable = this.bound.pop();
                try {
                    closeable.close();
                } catch (Exception e) {
                    this.getLogger().log(Level.SEVERE, "Failed to close " + closeable, e);
                }
            }
        }
    }
}
