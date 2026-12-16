package org.hanayori.aster.component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A class whose {@link Bean}, {@link Singleton} and {@link Factory} methods provide components. Itself a lazy
 * singleton, created when one of its non-static methods is first needed.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE})
public @interface Configuration {
}
