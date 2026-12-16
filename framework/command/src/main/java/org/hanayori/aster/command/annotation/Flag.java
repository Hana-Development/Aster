package org.hanayori.aster.command.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A named parameter given as {@code --name value} or {@code -n value}, anywhere after the command path. Required
 * unless {@link Optional} or {@link Default}. Quote values with spaces: {@code --reason "being mean"}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Flag {

    /**
     * Long name; empty uses the parameter name.
     */
    String value() default "";

    /**
     * Short name; {@code '\0'} uses the first letter of the long name.
     */
    char shorthand() default '\0';
}
