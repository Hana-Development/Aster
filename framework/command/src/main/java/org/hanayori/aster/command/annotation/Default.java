package org.hanayori.aster.command.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Input used when the argument is omitted, parsed like typed input. For {@code Player} parameters,
 * {@code "me"}, {@code "@p"} or {@code "self"} resolve to the player running the command.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Default {

    String value();
}
