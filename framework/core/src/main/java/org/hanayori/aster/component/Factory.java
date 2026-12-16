package org.hanayori.aster.component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A new instance for every injection. The container doesn't own these: they get their {@code @Inject} fields but no
 * {@link ComponentProcessor} or lifecycle annotations such as {@link PostInit}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Factory {

    /**
     * The only types it is injectable as; empty means itself and every supertype.
     */
    Class<?>[] binds() default {};
}
