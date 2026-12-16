package org.hanayori.aster.component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Called on disable, in reverse creation order, after {@link ComponentProcessor#destroy} and listener unregistration. Put it on a no-argument method; superclass methods run first.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface PostDestroy {
}
