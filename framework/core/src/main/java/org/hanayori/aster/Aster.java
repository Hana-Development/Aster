package org.hanayori.aster;

import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;

/**
 * Static entry points into Aster for code outside the component container.
 */
@UtilityClass
public class Aster {

    /**
     * Fills the {@code @Inject} fields of an object Aster didn't create (one made with {@code new}), from the
     * container of the plugin whose jar provides its class. Call it first thing in the constructor, or apply the
     * {@code org.hanayori.aster} Gradle plugin, which adds this call to every class with {@code @Inject} fields.
     *
     * @param instance the object to inject
     * @param <T>      the object type
     * @return {@code instance}
     * @throws IllegalStateException if that plugin is not an Aster plugin
     */
    public <T> @NotNull T inject(@NotNull T instance) {
        return AsterLoader.getContainer(AsterLoader.getPlugin(instance.getClass())).injectFields(instance);
    }

    /**
     * Fills the static {@code @Inject} fields declared on {@code type}, from the container of the plugin whose jar
     * provides it. Classes in the plugin's scanned package have their static {@code @Inject} fields filled
     * automatically on container start.
     *
     * @param type the class whose static {@code @Inject} fields to fill
     * @throws IllegalStateException if that plugin is not an Aster plugin
     */
    public void inject(@NotNull Class<?> type) {
        AsterLoader.getContainer(AsterLoader.getPlugin(type)).injectStaticFields(type);
    }
}
