package org.hanayori.aster.util;

import lombok.experimental.UtilityClass;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Number parsing and Roman numerals.
 */
@UtilityClass
public class NumberUtil {

    private final Pattern NUMBER_PATTERN = Pattern.compile("-?\\d+(\\.\\d+)?");

    /**
     * @param input the text, or {@code null}
     * @return {@code true} if it is a plain decimal number such as {@code -12} or {@code 3.5}
     */
    public boolean isNumber(String input) {
        return input != null && NUMBER_PATTERN.matcher(input).matches();
    }

    /**
     * @param input the text
     * @return an {@link Integer} if it fits, else a {@link Long} for whole numbers, or a {@link Double}
     * @throws IllegalArgumentException if it is not a number or is too large for a {@code long}
     */
    public Number fromString(String input) {
        if (!isNumber(input)) {
            throw new IllegalArgumentException("Input is not a valid number: " + input);
        }

        try {
            if (!input.contains(".")) {
                long val = Long.parseLong(input);
                if (val >= Integer.MIN_VALUE && val <= Integer.MAX_VALUE) {
                    return (int) val;
                }
                return val;
            }
            return Double.parseDouble(input);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Input exceeds standard numeric bounds: " + input, e);
        }
    }

    /**
     * @param input        the text
     * @param defaultValue the value if it is not an {@code int}
     * @return the parsed value, or {@code defaultValue}
     */
    public int getInt(String input, int defaultValue) {
        if (!isNumber(input)) return defaultValue;
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * @param input        the text
     * @param defaultValue the value if it is not a number
     * @return the parsed value, or {@code defaultValue}
     */
    public double getDouble(String input, double defaultValue) {
        if (!isNumber(input)) return defaultValue;
        try {
            return Double.parseDouble(input);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * @param number a number from 1 to 3999
     * @return the Roman numeral, e.g. {@code 14} → {@code XIV}
     * @throws IllegalArgumentException if {@code number} is out of range
     */
    public String toRoman(int number) {
        if (number <= 0 || number > 3999) {
            throw new IllegalArgumentException("Value must be between 1 and 3999");
        }

        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] romanLiterals = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};

        StringBuilder roman = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (number >= values[i]) {
                number -= values[i];
                roman.append(romanLiterals[i]);
            }
        }
        return roman.toString();
    }

    /**
     * @param s an uppercase Roman numeral
     * @return its value, e.g. {@code XIV} → {@code 14}
     * @throws NullPointerException if {@code s} has a character that isn't a Roman numeral
     */
    public int fromRoman(String s) {
        Map<Character, Integer> map = Map.of(
            'I', 1, 'V', 5, 'X', 10, 'L', 50, 'C', 100, 'D', 500, 'M', 1000
        );
        int result = 0;
        for (int i = 0; i < s.length(); i++) {
            int current = map.get(s.charAt(i));
            if (i + 1 < s.length() && map.get(s.charAt(i + 1)) > current) {
                result -= current;
            } else {
                result += current;
            }
        }
        return result;
    }
}
