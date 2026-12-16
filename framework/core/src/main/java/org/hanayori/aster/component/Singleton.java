package org.hanayori.aster.component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Like {@link Bean}, a singleton created the first time something needs it, but injectable only as {@link #binds()}
 * when given.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Singleton {

    /**
     * The only types it is injectable as; empty means itself and every supertype.
     */
    Class<?>[] binds() default {};
}
