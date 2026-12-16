package org.hanayori.aster.util.logger;

import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Logs through the server's root logger, with optional {@link String#format} arguments and source class prefix.
 */
@UtilityClass
public class Log {

    private final Logger LOGGER = Logger.getLogger(StringUtils.EMPTY);

    /**
     * Logs at {@link Level#FINE}.
     *
     * @param message the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace the format arguments
     */
    public void debug(String message, Object... replace) {
        log(Level.FINE, null, null, message, replace);
    }

    /**
     * Logs at {@link Level#INFO}.
     *
     * @param message the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace the format arguments
     */
    public void info(String message, Object... replace) {
        log(Level.INFO, null, null, message, replace);
    }

    /**
     * Logs at {@link Level#WARNING}.
     *
     * @param message the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace the format arguments
     */
    public void warn(String message, Object... replace) {
        log(Level.WARNING, null, null, message, replace);
    }

    /**
     * Logs at {@link Level#WARNING}.
     *
     * @param throwable the error to log with its stack trace
     * @param message   the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace   the format arguments
     */
    public void warn(Throwable throwable, String message, Object... replace) {
        log(Level.WARNING, null, throwable, message, replace);
    }

    /**
     * Logs at {@link Level#SEVERE}.
     *
     * @param message the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace the format arguments
     */
    public void error(String message, Object... replace) {
        log(Level.SEVERE, null, null, message, replace);
    }

    /**
     * Logs at {@link Level#SEVERE}.
     *
     * @param throwable the error to log with its stack trace
     * @param message   the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace   the format arguments
     */
    public void error(Throwable throwable, String message, Object... replace) {
        log(Level.SEVERE, null, throwable, message, replace);
    }

    /**
     * Logs at {@link Level#FINE}.
     *
     * @param source  the class to prefix the message with
     * @param message the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace the format arguments
     */
    public void debug(Class<?> source, String message, Object... replace) {
        log(Level.FINE, source, null, message, replace);
    }

    /**
     * Logs at {@link Level#INFO}.
     *
     * @param source  the class to prefix the message with
     * @param message the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace the format arguments
     */
    public void info(Class<?> source, String message, Object... replace) {
        log(Level.INFO, source, null, message, replace);
    }

    /**
     * Logs at {@link Level#WARNING}.
     *
     * @param source  the class to prefix the message with
     * @param message the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace the format arguments
     */
    public void warn(Class<?> source, String message, Object... replace) {
        log(Level.WARNING, source, null, message, replace);
    }

    /**
     * Logs at {@link Level#WARNING}.
     *
     * @param source    the class to prefix the message with
     * @param throwable the error to log with its stack trace
     * @param message   the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace   the format arguments
     */
    public void warn(Class<?> source, Throwable throwable, String message, Object... replace) {
        log(Level.WARNING, source, throwable, message, replace);
    }

    /**
     * Logs at {@link Level#SEVERE}.
     *
     * @param source  the class to prefix the message with
     * @param message the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace the format arguments
     */
    public void error(Class<?> source, String message, Object... replace) {
        log(Level.SEVERE, source, null, message, replace);
    }

    /**
     * Logs at {@link Level#SEVERE}.
     *
     * @param source    the class to prefix the message with
     * @param throwable the error to log with its stack trace
     * @param message   the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace   the format arguments
     */
    public void error(Class<?> source, Throwable throwable, String message, Object... replace) {
        log(Level.SEVERE, source, throwable, message, replace);
    }

    /**
     * Logs a message if {@code level} is enabled.
     *
     * @param level     the level
     * @param source    the class to prefix the message with, or {@code null}
     * @param throwable the error to log with its stack trace, or {@code null}
     * @param message   the message, a {@link String#format} pattern when {@code replace} is given
     * @param replace   the format arguments
     */
    public void log(Level level, Class<?> source, Throwable throwable, String message, Object... replace) {
        if (!LOGGER.isLoggable(level)) {
            return;
        }

        String formatted = format(source, message, replace);

        if (throwable != null) {
            LOGGER.log(level, formatted, throwable);
        } else {
            LOGGER.log(level, formatted);
        }
    }

    private String format(Class<?> source, String message, Object... replace) {
        String msg = (replace == null || replace.length == 0) ? message : String.format(message, replace);
        return (source != null) ? "[" + source.getName() + "] " + msg : msg;
    }
}
