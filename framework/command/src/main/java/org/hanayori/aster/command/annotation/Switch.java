package org.hanayori.aster.command.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A boolean parameter that is {@code true} when {@code --name} or {@code -n} is present, anywhere after the command
 * path. Short switches combine: {@code -sp} is {@code -s -p}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Switch {

    /**
     * Long name; empty uses the parameter name.
     */
    String value() default "";

    /**
     * Short name; {@code '\0'} uses the first letter of the long name.
     */
    char shorthand() default '\0';
}
