package org.hanayori.aster.component;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Called right after the component is constructed and injected, before any {@link ComponentProcessor} sees it. Put it on a no-argument method; superclass methods run first.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface PreInit {
}
