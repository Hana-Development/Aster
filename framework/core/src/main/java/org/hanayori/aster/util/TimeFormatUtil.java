package org.hanayori.aster.util;

import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.time.DurationFormatUtils;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Formats durations for display. Negative durations count as zero.
 */
@UtilityClass
public class TimeFormatUtil {

    private final TimeUnit[] UNITS = {TimeUnit.DAYS, TimeUnit.HOURS, TimeUnit.MINUTES, TimeUnit.SECONDS};
    private final String[] NAMES = {"Day", "Hour", "Minute", "Second"};

    /**
     * Formats with a pattern of {@code d} days, {@code H} hours, {@code m} minutes, {@code s} seconds and {@code S}
     * milliseconds; repeat a letter to pad it, quote text with {@code '}. The largest unit in the pattern absorbs the
     * ones left out, so 3700 seconds as {@code "mm:ss"} is {@code 61:40}.
     * <p>
     * 65 seconds: {@code "HH:mm:ss"} → {@code 00:01:05}, {@code "mm:ss"} → {@code 01:05}, {@code "m:ss"} → {@code 1:05}.
     *
     * @param duration the amount of time
     * @param unit     the unit of {@code duration}
     * @param pattern  the format pattern
     * @return the formatted duration
     */
    public String format(@NotNull Number duration, @NotNull TimeUnit unit, @NotNull String pattern) {
        return DurationFormatUtils.formatDuration(toMillis(duration, unit), pattern);
    }

    /**
     * Every non-zero unit from days to seconds, e.g. 65 seconds → {@code 1 Minute, 5 Seconds}.
     *
     * @param duration the amount of time
     * @param unit     the unit of {@code duration}
     * @return the duration in words, {@code 0 Seconds} when under a second
     */
    public String words(@NotNull Number duration, @NotNull TimeUnit unit) {
        long seconds = toMillis(duration, unit) / 1000;
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < UNITS.length; i++) {
            long size = UNITS[i].toSeconds(1);
            long amount = seconds / size;
            seconds %= size;
            if (amount > 0) {
                parts.add(word(amount, NAMES[i]));
            }
        }
        return parts.isEmpty() ? word(0, "Second") : String.join(", ", parts);
    }

    /**
     * Only the largest non-zero unit, rounded down, e.g. 65 seconds → {@code 1 Minute}.
     *
     * @param duration the amount of time
     * @param unit     the unit of {@code duration}
     * @return the duration in words, {@code 0 Seconds} when under a second
     */
    public String largest(@NotNull Number duration, @NotNull TimeUnit unit) {
        long seconds = toMillis(duration, unit) / 1000;
        for (int i = 0; i < UNITS.length; i++) {
            long amount = seconds / UNITS[i].toSeconds(1);
            if (amount > 0) {
                return word(amount, NAMES[i]);
            }
        }
        return word(0, "Second");
    }

    private long toMillis(Number duration, TimeUnit unit) {
        return Math.max(0, Math.round(duration.doubleValue() * unit.toNanos(1) / 1_000_000.0));
    }

    private String word(long amount, String name) {
        return amount + " " + (amount == 1 ? name : name + "s");
    }
}
