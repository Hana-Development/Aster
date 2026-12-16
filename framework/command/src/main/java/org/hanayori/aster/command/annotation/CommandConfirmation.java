package org.hanayori.aster.command.annotation;

import org.apache.commons.lang3.StringUtils;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface CommandConfirmation {

    String message() default "Please confirm to execute this command by enter this command again!";

    String expireMessage() default StringUtils.EMPTY;

    long duration() default 5_000L;
}
