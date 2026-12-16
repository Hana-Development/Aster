package org.hanayori.aster.util;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.UtilityClass;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Formats the current date and time.
 */
@UtilityClass
public class DateUtil {

    /**
     * @param format the date pattern
     * @return today's date in the server's time zone, e.g. {@code 04/11/2026}
     */
    public String getDate(DateFormat format) {
        return LocalDateTime.now().format(format.getFormatter());
    }

    /**
     * @param format the time pattern
     * @return the current time in the server's time zone, e.g. {@code 03:15 PM}
     */
    public String getTime(TimeFormat format) {
        return LocalDateTime.now().format(format.getFormatter());
    }

    /**
     * Date patterns by field order.
     */
    @Getter
    @RequiredArgsConstructor
    public enum DateFormat {
        DMY("dd/MM/yyyy"),
        YMD("yyyy/MM/dd"),
        MDY("MM/dd/yyyy");

        private final String pattern;

        /**
         * @return a new formatter for this pattern
         */
        public DateTimeFormatter getFormatter() {
            return DateTimeFormatter.ofPattern(pattern);
        }
    }

    /**
     * 12- or 24-hour clock patterns.
     */
    @Getter
    @RequiredArgsConstructor
    public enum TimeFormat {
        TWELVE_HOUR("hh:mm a"),
        TWENTY_FOUR_HOUR("HH:mm");

        private final String pattern;

        /**
         * @return a new formatter for this pattern
         */
        public DateTimeFormatter getFormatter() {
            return DateTimeFormatter.ofPattern(pattern);
        }
    }
}