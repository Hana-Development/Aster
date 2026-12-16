package org.hanayori.aster.database.sql;

import lombok.Getter;
import org.hanayori.aster.database.sql.database.DatabaseType;
import org.hanayori.aster.database.sql.dialect.Dialect;
import org.hanayori.aster.database.sql.dialect.Dialects;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Represents the configuration for connecting to a database.
 * This record encapsulates the database connection details, including the username, password, port, host,
 * database name, and debug mode.
 */
@Getter
public class DatabaseConfiguration {
    private final String user;
    private final String password;
    private final int port;
    private final String host;
    private final String database;
    private final boolean debug;
    private final DatabaseType databaseType;
    private final Integer maximumPoolSize;
    private final Integer minimumIdle;
    /**
     * Hikari max connection lifetime in milliseconds. {@code null} keeps the library default.
     * {@code 0} disables retirement. Hikari rejects values below 30 seconds.
     */
    private final Long maxLifetime;
    /**
     * Hikari connection timeout in milliseconds. {@code null} keeps the library default.
     */
    private final Long connectionTimeout;
    /**
     * Hikari leak detection threshold in milliseconds. {@code 0} disables it, {@code null} keeps
     * the library default.
     */
    private final Long leakDetectionThreshold;
    /**
     * Driver properties added to, or replacing, the ones Aster sets, for example
     * {@code useSSL=true} or {@code sslmode=require}.
     * -- GETTER --
     *
     * @return the driver properties set with {@link #withProperty(String, String)}
     */
    private final Map<String, String> properties;

    public DatabaseConfiguration(String user, String password, int port, String host,
                                 String database, boolean debug, DatabaseType databaseType) {
        this(user, password, port, host, database, debug, databaseType, null, null);
    }

    public DatabaseConfiguration(String user, String password, int port, String host,
                                 String database, boolean debug, DatabaseType databaseType,
                                 Integer maximumPoolSize, Integer minimumIdle) {
        this(user, password, port, host, database, debug, databaseType, maximumPoolSize, minimumIdle, null);
    }

    public DatabaseConfiguration(String user, String password, int port, String host,
                                 String database, boolean debug, DatabaseType databaseType,
                                 Integer maximumPoolSize, Integer minimumIdle, Long maxLifetime) {
        this(user, password, port, host, database, debug, databaseType, maximumPoolSize, minimumIdle, maxLifetime,
            null, null, Collections.emptyMap());
    }

    private DatabaseConfiguration(String user, String password, int port, String host,
                                  String database, boolean debug, DatabaseType databaseType,
                                  Integer maximumPoolSize, Integer minimumIdle, Long maxLifetime,
                                  Long connectionTimeout, Long leakDetectionThreshold, Map<String, String> properties) {
        this.user = user;
        this.password = password;
        this.port = port;
        this.host = host;
        this.database = database;
        this.debug = debug;
        this.databaseType = databaseType;
        this.maximumPoolSize = maximumPoolSize;
        this.minimumIdle = minimumIdle;
        this.maxLifetime = maxLifetime;
        this.connectionTimeout = connectionTimeout;
        this.leakDetectionThreshold = leakDetectionThreshold;
        this.properties = Collections.unmodifiableMap(new LinkedHashMap<>(properties));
    }

    public static DatabaseConfiguration create(String user, String password, int port, String host, String database, DatabaseType databaseType) {
        return new DatabaseConfiguration(user, password, port, host, database, false, databaseType);
    }

    public static DatabaseConfiguration create(String user, String password, int port, String host, String database) {
        return new DatabaseConfiguration(user, password, port, host, database, false, DatabaseType.MYSQL);
    }

    public static DatabaseConfiguration createMariaDb(String user, String password, int port, String host, String database) {
        return new DatabaseConfiguration(user, password, port, host, database, false, DatabaseType.MARIADB);
    }

    public static DatabaseConfiguration create(String user, String password, int port, String host, String database, boolean debug) {
        return new DatabaseConfiguration(user, password, port, host, database, debug, DatabaseType.MYSQL);
    }

    public static DatabaseConfiguration createMariaDb(String user, String password, int port, String host, String database, boolean debug) {
        return new DatabaseConfiguration(user, password, port, host, database, debug, DatabaseType.MARIADB);
    }

    public static DatabaseConfiguration create(String user, String password, String host, String database, DatabaseType databaseType) {
        return new DatabaseConfiguration(user, password, 3306, host, database, false, databaseType);
    }

    public static DatabaseConfiguration create(String user, String password, int port, String host, String database, boolean debug, DatabaseType databaseType) {
        return new DatabaseConfiguration(user, password, port, host, database, debug, databaseType);
    }

    public static DatabaseConfiguration createMariaDb(String user, String password, String host, String database) {
        return new DatabaseConfiguration(user, password, 3306, host, database, false, DatabaseType.MARIADB);
    }

    public static DatabaseConfiguration sqlite(boolean debug) {
        return new DatabaseConfiguration(null, null, 0, null, null, debug, DatabaseType.SQLITE);
    }

    /**
     * An embedded H2 database stored at {@code file} (H2 adds {@code .mv.db}), for example
     * {@code new File(plugin.getDataFolder(), "database")}.
     */
    public static DatabaseConfiguration h2(java.io.File file, boolean debug) {
        return h2(file, "sa", "", debug);
    }

    /**
     * Like {@link #h2(java.io.File, boolean)}, as {@code user}. H2 keeps the user that created the file, so an
     * existing file only opens with that user.
     */
    public static DatabaseConfiguration h2(java.io.File file, String user, String password, boolean debug) {
        return new DatabaseConfiguration(user, password, 0, null, file.getAbsolutePath(), debug, DatabaseType.H2);
    }

    public static DatabaseConfiguration createPostgreSql(String user, String password, int port, String host, String database, boolean debug) {
        return new DatabaseConfiguration(user, password, port, host, database, debug, DatabaseType.POSTGRESQL);
    }

    /**
     * Turns a statement built by Aster into the one sent to the database: lets the dialect
     * rewrite identifier quoting.
     *
     * @param sql the statement, with MySQL-style backtick quoting
     * @return the statement for the configured engine
     */
    public String prepare(String sql) {
        return this.getDialect().translate(sql);
    }

    public Dialect getDialect() {
        return Dialects.of(this.databaseType);
    }

    public DatabaseConfiguration withPoolSettings(Integer maximumPoolSize, Integer minimumIdle) {
        return new DatabaseConfiguration(this.user, this.password, this.port, this.host,
            this.database, this.debug, this.databaseType, maximumPoolSize, minimumIdle, this.maxLifetime,
            this.connectionTimeout, this.leakDetectionThreshold, this.properties);
    }

    /**
     * @param connectionTimeout      how long, in milliseconds, to wait for a pooled connection, or
     *                               {@code null} for the default (10 seconds)
     * @param leakDetectionThreshold how long, in milliseconds, a connection can be held before
     *                               Hikari logs a possible leak, {@code 0} to disable, or
     *                               {@code null} for the default (10 seconds)
     */
    public DatabaseConfiguration withTimeouts(Long connectionTimeout, Long leakDetectionThreshold) {
        return new DatabaseConfiguration(this.user, this.password, this.port, this.host,
            this.database, this.debug, this.databaseType, this.maximumPoolSize, this.minimumIdle, this.maxLifetime,
            connectionTimeout, leakDetectionThreshold, this.properties);
    }

    /**
     * Adds a driver property, used by pooled and plain connections. It replaces a property Aster
     * sets with the same name, for example {@code withProperty("useSSL", "true")} on MySQL or
     * {@code withProperty("sslmode", "require")} on PostgreSQL.
     */
    public DatabaseConfiguration withProperty(String key, String value) {
        Map<String, String> properties = new LinkedHashMap<>(this.properties);
        properties.put(key, value);
        return new DatabaseConfiguration(this.user, this.password, this.port, this.host,
            this.database, this.debug, this.databaseType, this.maximumPoolSize, this.minimumIdle, this.maxLifetime,
            this.connectionTimeout, this.leakDetectionThreshold, properties);
    }

    /**
     * @param maxLifetime connection lifetime in milliseconds, {@code 0} to keep connections until the pool closes, or {@code null} for the default
     */
    public DatabaseConfiguration withMaxLifetime(Long maxLifetime) {
        return new DatabaseConfiguration(this.user, this.password, this.port, this.host,
            this.database, this.debug, this.databaseType, this.maximumPoolSize, this.minimumIdle, maxLifetime,
            this.connectionTimeout, this.leakDetectionThreshold, this.properties);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DatabaseConfiguration that = (DatabaseConfiguration) o;
        return port == that.port &&
            debug == that.debug &&
            Objects.equals(user, that.user) &&
            Objects.equals(password, that.password) &&
            Objects.equals(host, that.host) &&
            Objects.equals(database, that.database) &&
            databaseType == that.databaseType &&
            Objects.equals(maximumPoolSize, that.maximumPoolSize) &&
            Objects.equals(minimumIdle, that.minimumIdle) &&
            Objects.equals(maxLifetime, that.maxLifetime) &&
            Objects.equals(connectionTimeout, that.connectionTimeout) &&
            Objects.equals(leakDetectionThreshold, that.leakDetectionThreshold) &&
            Objects.equals(properties, that.properties);
    }

    @Override
    public int hashCode() {
        return Objects.hash(user, password, port, host, database, debug, databaseType, maximumPoolSize, minimumIdle, maxLifetime,
            connectionTimeout, leakDetectionThreshold, properties);
    }

    @Override
    public String toString() {
        return "DatabaseConfiguration{" +
            "user='" + user + '\'' +
            ", password=" + (password == null ? "null" : "'****'") +
            ", port=" + port +
            ", host='" + host + '\'' +
            ", database='" + database + '\'' +
            ", debug=" + debug +
            ", databaseType=" + databaseType +
            ", maximumPoolSize=" + maximumPoolSize +
            ", minimumIdle=" + minimumIdle +
            ", maxLifetime=" + maxLifetime +
            ", connectionTimeout=" + connectionTimeout +
            ", leakDetectionThreshold=" + leakDetectionThreshold +
            ", properties=" + properties.keySet() +
            '}';
    }
}
