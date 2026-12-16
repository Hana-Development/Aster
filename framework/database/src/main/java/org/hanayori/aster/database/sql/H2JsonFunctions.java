package org.hanayori.aster.database.sql;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;

/**
 * JSON path functions for H2, which has none of its own, registered with {@code CREATE ALIAS} so repository
 * queries into JSON fields run in the database as on the other engines.
 */
public final class H2JsonFunctions {

    public static final String NUMBER = "ASTER_JSON_NUMBER";
    public static final String TEXT = "ASTER_JSON_TEXT";

    private H2JsonFunctions() {
    }

    public static void register(RequestHelper requests) {
        String type = H2JsonFunctions.class.getName();
        requests.execute("CREATE ALIAS IF NOT EXISTS " + NUMBER + " DETERMINISTIC FOR '" + type + ".number'");
        requests.execute("CREATE ALIAS IF NOT EXISTS " + TEXT + " DETERMINISTIC FOR '" + type + ".text'");
    }

    /**
     * @param path keys joined by dots, empty for the whole document
     * @return the number there, or {@code null} if it is missing or not a number
     */
    public static @Nullable BigDecimal number(@Nullable String json, String path) {
        return walk(json, path) instanceof JsonPrimitive primitive && primitive.isNumber() ? primitive.getAsBigDecimal() : null;
    }

    /**
     * @param type {@code string} or {@code boolean}
     * @return the value there as text ({@code true}/{@code false} for a boolean), or {@code null} if it is missing or
     * not of that type
     */
    public static @Nullable String text(@Nullable String json, String path, String type) {
        if (!(walk(json, path) instanceof JsonPrimitive primitive)) {
            return null;
        }
        boolean matches = switch (type) {
            case "string" -> primitive.isString();
            case "boolean" -> primitive.isBoolean();
            default -> false;
        };
        return matches ? primitive.getAsString() : null;
    }

    private static @Nullable JsonElement walk(@Nullable String json, String path) {
        if (json == null) {
            return null;
        }
        JsonElement current = JsonParser.parseString(json);
        if (path.isEmpty()) {
            return current;
        }
        for (String key : path.split("\\.")) {
            if (!current.isJsonObject() || (current = current.getAsJsonObject().get(key)) == null) {
                return null;
            }
        }
        return current;
    }
}
