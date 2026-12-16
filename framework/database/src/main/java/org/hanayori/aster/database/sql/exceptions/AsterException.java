package org.hanayori.aster.database.sql.exceptions;

/**
 * Base exception for all Aster library exceptions.
 */
public class AsterException extends RuntimeException {

    public AsterException(String message) {
        super(message);
    }

    public AsterException(String message, Throwable cause) {
        super(message, cause);
    }
}