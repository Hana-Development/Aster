package org.hanayori.aster.database;

import com.google.gson.Gson;
import org.hanayori.aster.config.Mapper;
import org.hanayori.aster.database.sql.H2JsonFunctions;
import org.hanayori.aster.database.sql.MigrationManager;
import org.hanayori.aster.database.sql.RequestHelper;
import org.hanayori.aster.database.sql.SchemaBuilder;
import org.hanayori.aster.database.sql.conditions.ColumnDefinition;
import org.hanayori.aster.database.sql.database.DatabaseType;
import org.hanayori.aster.database.sql.database.Schema;
import org.hanayori.aster.database.sql.database.StatementBinder;
import org.hanayori.aster.database.sql.exceptions.DatabaseException;
import org.hanayori.aster.database.sql.security.SqlIdentifiers;
import org.jetbrains.annotations.Nullable;
import org.postgresql.util.PGobject;

import java.lang.reflect.Field;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * One table per collection: an {@code _id} key column, then one column per entity field. Objects, lists and maps
 * are stored as JSON: a native {@code JSON} column on MySQL and MariaDB, {@code JSONB} on PostgreSQL, text on SQLite
 * and H2. Tables created before keep their text columns, which still read and write the same. Queries into JSON
 * fields run in the database on every engine, through {@link H2JsonFunctions} on H2.
 */
final class SqlBackend implements Backend {

    private static final String ID = "_id";
    // inlined into JSON paths, so only plain names in any key style
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]+");

    private enum Kind {TEXT, KEY, INTEGER, DECIMAL, BOOLEAN, JSON}

    private final SqlService sql;
    private final RequestHelper requests;
    private final Mapper mapper;
    private final Gson gson;
    private final DatabaseType type;
    private final Map<String, Map<String, Kind>> tables = new ConcurrentHashMap<>();

    SqlBackend(SqlService sql, Mapper mapper, Gson gson) {
        this.sql = sql;
        // a failed read must throw: an empty result would let the caller overwrite the stored entity
        this.requests = new RequestHelper(sql.getConnection(), sql.getLogger()).setStrictReads(true);
        this.mapper = mapper;
        this.gson = gson;
        this.type = sql.getConnection().getDatabaseConfiguration().getDatabaseType();
        if (this.type == DatabaseType.H2) {
            H2JsonFunctions.register(this.requests);
        }
    }

    @Override
    public void prepare(String collection, Class<?> type) {
        Map<String, Kind> columns = new LinkedHashMap<>();
        for (Field field : Mapper.fields(type)) {
            columns.put(this.mapper.key(field), this.kind(field.getType()));
        }

        try {
            SchemaBuilder.create(null, collection, schema -> {
                schema.string(ID, 255).primary();
                columns.forEach((name, kind) -> this.column(schema, name, kind));
            }).execute(this.sql.getConnection(), this.sql.getLogger());
        } catch (SQLException e) {
            throw new DatabaseException("create", collection, e);
        }
        // fields added to the entity since the table was created
        MigrationManager.addMissingColumns(this.sql.getConnection(), this.sql.getLogger(),
            SchemaBuilder.create(null, collection, schema -> columns.forEach((name, kind) -> this.column(schema, name, kind))));
        this.tables.put(collection, columns);
    }

    @Override
    public @Nullable Map<String, Object> find(String collection, String id) {
        List<Map<String, Object>> rows = this.requests.select(collection, schema -> schema.where(ID, id));
        return rows.isEmpty() ? null : this.read(collection, rows.getFirst());
    }

    @Override
    public List<Map<String, Object>> findAll(String collection) {
        return this.requests.select(collection, schema -> {
        }).stream().map(row -> this.read(collection, row)).toList();
    }

    @Override
    public List<Map<String, Object>> findBy(String collection, String path, Object value) {
        Kind kind = this.columns(collection).get(path);
        if (kind != null && kind != Kind.JSON) {
            return this.requests.select(collection, schema -> schema.where(path, value)).stream()
                .map(row -> this.read(collection, row)).toList();
        }

        String[] keys = keys(path);
        if (this.columns(collection).get(keys[0]) != Kind.JSON) {
            return List.of(); // no such field, or a path into one that is not JSON
        }
        String column = SqlIdentifiers.quote(keys[0]);
        String[] inner = Arrays.copyOfRange(keys, 1, keys.length);
        String stored = switch (value) {
            case Number ignored -> this.jsonNumber(column, inner);
            case Boolean ignored -> this.jsonText(column, inner, "boolean");
            default -> this.jsonText(column, inner, "string");
        };
        return this.query(collection, "WHERE " + stored + " = ?", value instanceof Boolean ? value.toString() : value);
    }

    @Override
    public List<Map<String, Object>> findTop(String collection, String path, int limit) {
        String[] keys = keys(path);
        Kind kind = this.columns(collection).get(keys[0]);
        String value;
        if (keys.length == 1 && (kind == Kind.INTEGER || kind == Kind.DECIMAL)) {
            value = SqlIdentifiers.quote(keys[0]);
        } else if (keys.length > 1 && kind == Kind.JSON) {
            value = this.jsonNumber(SqlIdentifiers.quote(keys[0]), Arrays.copyOfRange(keys, 1, keys.length));
        } else {
            throw new IllegalArgumentException("findTop needs a numeric field or a path into a JSON field: " + path);
        }
        return this.query(collection, "WHERE " + value + " IS NOT NULL ORDER BY " + value + " DESC"
            + this.sql.getConnection().getDatabaseConfiguration().getDialect().limitClause(limit, null));
    }

    private List<Map<String, Object>> query(String collection, String conditions, Object... parameters) {
        return this.requests.query("SELECT * FROM " + SqlIdentifiers.quote(collection) + " " + conditions, resultSet -> {
            ResultSetMetaData metaData = resultSet.getMetaData();
            Map<String, Object> row = new LinkedHashMap<>();
            for (int i = 1; i <= metaData.getColumnCount(); i++) {
                row.put(metaData.getColumnLabel(i), StatementBinder.read(resultSet, i));
            }
            return this.read(collection, row);
        }, parameters);
    }

    /**
     * @throws IllegalArgumentException if a part is not a plain name; they are inlined into JSON paths
     */
    private static String[] keys(String path) {
        String[] keys = path.split("\\.");
        for (String key : keys) {
            if (!KEY.matcher(key).matches()) {
                throw new IllegalArgumentException("Path parts must be letters, digits, _ or -: " + path);
            }
        }
        return keys;
    }

    /**
     * @param keys path inside the JSON column, empty for the whole value
     * @return an expression for the number there, NULL where it is missing or not a number
     */
    private String jsonNumber(String column, String[] keys) {
        return switch (this.type) {
            case MYSQL, MARIADB -> {
                String value = mysqlExtract(column, keys);
                // 35 integer and 30 decimal digits: exact for every long and practically every double
                yield "(CASE WHEN JSON_TYPE(" + value + ") IN ('INTEGER', 'UNSIGNED INTEGER', 'DOUBLE', 'DECIMAL')"
                    + " THEN CAST(" + value + " AS DECIMAL(65, 30)) END)";
            }
            case POSTGRESQL -> {
                String value = postgresExtract(column, keys);
                yield "(CASE WHEN jsonb_typeof(" + value + ") = 'number' THEN CAST(" + value + " #>> '{}' AS NUMERIC) END)";
            }
            case SQLITE -> {
                String value = "json_extract(" + column + ", '" + jsonPath(keys) + "')";
                yield "(CASE WHEN json_type(" + column + ", '" + jsonPath(keys) + "') IN ('integer', 'real') THEN " + value + " END)";
            }
            case H2 -> H2JsonFunctions.NUMBER + "(" + column + ", '" + String.join(".", keys) + "')";
        };
    }

    /**
     * @param jsonType {@code string} or {@code boolean}
     * @return an expression for the value there as text ({@code true}/{@code false} for a boolean), NULL where it is
     * missing or of another type
     */
    private String jsonText(String column, String[] keys, String jsonType) {
        return switch (this.type) {
            case MYSQL, MARIADB -> {
                String value = mysqlExtract(column, keys);
                yield "(CASE WHEN JSON_TYPE(" + value + ") = '" + jsonType.toUpperCase(Locale.ROOT) + "' THEN JSON_UNQUOTE(" + value + ") END)";
            }
            case POSTGRESQL -> {
                String value = postgresExtract(column, keys);
                yield "(CASE WHEN jsonb_typeof(" + value + ") = '" + jsonType + "' THEN " + value + " #>> '{}' END)";
            }
            case SQLITE -> {
                // json_type is 'text' for a string and 'true' / 'false' for a boolean
                String type = "json_type(" + column + ", '" + jsonPath(keys) + "')";
                yield jsonType.equals("boolean") ? "(CASE WHEN " + type + " IN ('true', 'false') THEN " + type + " END)"
                    : "(CASE WHEN " + type + " = 'text' THEN json_extract(" + column + ", '" + jsonPath(keys) + "') END)";
            }
            case H2 -> H2JsonFunctions.TEXT + "(" + column + ", '" + String.join(".", keys) + "', '" + jsonType + "')";
        };
    }

    private static String mysqlExtract(String column, String[] keys) {
        return "JSON_EXTRACT(" + column + ", '" + jsonPath(keys) + "')";
    }

    // the cast also covers tables made before JSONB columns, which hold text
    private static String postgresExtract(String column, String[] keys) {
        return "(CAST(" + column + " AS JSONB) #> '{" + String.join(",", keys) + "}')";
    }

    private static String jsonPath(String[] keys) {
        return "$" + Arrays.stream(keys).map(key -> ".\"" + key + "\"").collect(Collectors.joining());
    }

    @Override
    public void save(String collection, String id, Map<String, Object> document) {
        Map<String, Kind> columns = this.columns(collection);
        this.requests.upsert(collection, schema -> {
            schema.string(ID, id).primary();
            columns.forEach((name, kind) -> {
                Object value = document.get(name);
                schema.object(name, kind == Kind.JSON && value != null ? this.json(value) : value);
            });
        });
    }

    @Override
    public boolean delete(String collection, String id) {
        return this.requests.deleteAndCount(collection, schema -> schema.where(ID, id)) > 0;
    }

    @Override
    public long count(String collection) {
        return this.requests.count(collection, schema -> {
        });
    }

    @Override
    public void close() {
        this.sql.close();
    }

    private Map<String, Kind> columns(String collection) {
        Map<String, Kind> columns = this.tables.get(collection);
        if (columns == null) {
            throw new IllegalStateException("Collection '" + collection + "' was not prepared");
        }
        return columns;
    }

    private Map<String, Object> read(String collection, Map<String, Object> row) {
        Map<String, Object> document = new LinkedHashMap<>();
        this.columns(collection).forEach((name, kind) -> {
            Object value = row.get(name);
            if (value == null) {
                return;
            }
            document.put(name, switch (kind) {
                // String on MySQL / MariaDB / text columns, PGobject (whose toString is the JSON) on PostgreSQL
                case JSON -> this.gson.fromJson(value.toString(), Object.class);
                // SQLite returns booleans as 0 / 1
                case BOOLEAN -> value instanceof Number number ? number.intValue() != 0
                    : value instanceof Boolean ? value : "1".equals(value.toString()) || Boolean.parseBoolean(value.toString());
                case TEXT, KEY -> value.toString();
                default -> value;
            });
        });
        return document;
    }

    /**
     * From the field's Java type. A custom {@link org.hanayori.aster.config.Serializer} can turn a UUID, enum or
     * Character into anything, so those get a JSON column; the mapper never uses one for a String, number or boolean.
     */
    private Kind kind(Class<?> type) {
        Class<?> boxed = type == char.class ? Character.class : type;
        if ((boxed == UUID.class || boxed.isEnum() || boxed == Character.class) && this.mapper.hasSerializer(boxed)) {
            return Kind.JSON;
        }
        if (type == String.class || type == char.class || type == Character.class) {
            return Kind.TEXT;
        }
        if (type == UUID.class || type.isEnum()) {
            return Kind.KEY;
        }
        if (type == long.class || type == Long.class || type == int.class || type == Integer.class
            || type == short.class || type == Short.class || type == byte.class || type == Byte.class) {
            return Kind.INTEGER;
        }
        if (type == double.class || type == Double.class || type == float.class || type == Float.class) {
            return Kind.DECIMAL;
        }
        if (type == boolean.class || type == Boolean.class) {
            return Kind.BOOLEAN;
        }
        return Kind.JSON;
    }

    private Object json(Object value) {
        String json = this.gson.toJson(value);
        if (this.type != DatabaseType.POSTGRESQL) {
            return json;
        }
        // the driver sends a String as varchar, which PostgreSQL won't put in a jsonb column
        PGobject object = new PGobject();
        object.setType("jsonb");
        try {
            object.setValue(json);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return object;
    }

    private void column(Schema schema, String name, Kind kind) {
        switch (kind) {
            case TEXT -> schema.longText(name);
            // SQLite has no JSON type; H2's JSON type turns a bound String into a JSON string, not the document
            case JSON -> {
                switch (this.type) {
                    case POSTGRESQL -> schema.addColumn(new ColumnDefinition(name, "JSONB"));
                    case MYSQL, MARIADB -> schema.json(name);
                    default -> schema.longText(name);
                }
            }
            case KEY -> schema.string(name, 255);
            case INTEGER -> schema.bigInt(name);
            case DECIMAL -> schema.addColumn(new ColumnDefinition(name, "DOUBLE"));
            case BOOLEAN -> schema.bool(name);
        }
        schema.nullable();
    }
}
