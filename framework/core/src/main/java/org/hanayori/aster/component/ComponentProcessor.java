package org.hanayori.aster.component;

/**
 * A component that hooks into the lifecycle of every other component in its container and its children.
 */
public interface ComponentProcessor {

    /**
     * Called right after {@code component} is constructed and injected, before anything else can use it.
     * Processors are created before other components so they see every one.
     *
     * @param container the owning container
     * @param component the new component
     */
    default void init(ComponentContainer container, Object component) {
    }

    /**
     * Called once the container has started, or right after creation for a component created later.
     *
     * @param container the owning container
     * @param component the component
     */
    void process(ComponentContainer container, Object component);

    /**
     * Called on disable, in reverse creation order, after {@link PreDestroy} and before {@link PostDestroy}.
     *
     * @param container the owning container
     * @param component the component
     */
    default void destroy(ComponentContainer container, Object component) {
    }
}
