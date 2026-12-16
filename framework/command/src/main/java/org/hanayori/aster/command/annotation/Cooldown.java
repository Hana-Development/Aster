package org.hanayori.aster.command.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

/**
 * On a command method: the sender can't run it again until the cooldown passes. Only successful runs start the
 * cooldown; if the method throws, the sender isn't put on cooldown.
 * <p>
 * On a {@link org.hanayori.aster.command.CooldownHandle} parameter: sets the handle's default duration. The handle
 * does nothing by itself; call {@code cooldown()} to start it.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.PARAMETER})
public @interface Cooldown {

    long value();

    TimeUnit unit() default TimeUnit.SECONDS;
}
