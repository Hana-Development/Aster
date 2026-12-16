package org.hanayori.aster.config;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * How a field name such as {@code testBoolean} is written as a key.
 */
public enum KeyStyle {

    /**
     * {@code testBoolean}
     */
    CAMEL_CASE,
    /**
     * {@code test_boolean}
     */
    SNAKE_CASE,
    /**
     * {@code test-boolean}
     */
    KEBAB_CASE,
    /**
     * {@code TEST_BOOLEAN}
     */
    SCREAMING_SNAKE_CASE,
    /**
     * {@code TEST-BOOLEAN}
     */
    SCREAMING_KEBAB_CASE;

    private static final Pattern WORD_BOUNDARY = Pattern.compile("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])");

    public String apply(String fieldName) {
        return switch (this) {
            case CAMEL_CASE -> fieldName;
            case SNAKE_CASE -> join(fieldName, "_").toLowerCase(Locale.ROOT);
            case KEBAB_CASE -> join(fieldName, "-").toLowerCase(Locale.ROOT);
            case SCREAMING_SNAKE_CASE -> join(fieldName, "_").toUpperCase(Locale.ROOT);
            case SCREAMING_KEBAB_CASE -> join(fieldName, "-").toUpperCase(Locale.ROOT);
        };
    }

    private static String join(String fieldName, String separator) {
        return WORD_BOUNDARY.matcher(fieldName).replaceAll(separator).replace("_", separator);
    }
}
