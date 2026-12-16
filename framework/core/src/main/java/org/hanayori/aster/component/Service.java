package org.hanayori.aster.component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A singleton created as soon as the plugin enables. Can be injected as itself and every supertype. Use it for things
 * whose existence is the point: listeners, commands, processors, repositories.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
public @interface Service {
}
