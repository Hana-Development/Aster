package org.hanayori.aster.database.sql.dialect;

import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.database.DatabaseType;
import org.hanayori.aster.database.sql.security.SqlIdentifiers;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Embedded H2 file database in MySQL compatibility mode, so backticks, {@code AUTO_INCREMENT} and
 * {@code ON DUPLICATE KEY UPDATE} work unchanged. {@link DatabaseConfiguration#getDatabase()} is the file path.
 */
public class H2Dialect extends MySqlDialect {

    @Override
    public DatabaseType getType() {
        return DatabaseType.H2;
    }

    /**
     * Large objects, so text and blobs are not capped at H2's 1,000,000 VARCHAR/VARBINARY limit. H2 returns them as
     * {@code Clob}/{@code Blob}, which {@link org.hanayori.aster.database.sql.database.StatementBinder#read} turns
     * into the {@code String}/{@code byte[]} other drivers return.
     */
    @Override
    public String mapType(String type) {
        if (type == null) {
            return null;
        }
        return switch (type.toUpperCase(Locale.ROOT)) {
            case "LONGTEXT", "MEDIUMTEXT", "TEXT", "TINYTEXT" -> "CLOB";
            case "BLOB", "LONGBLOB", "MEDIUMBLOB", "TINYBLOB" -> "BLOB";
            default -> type;
        };
    }

    @Override
    public String tableOptions() {
        return "";
    }

    @Override
    public String limitClause(Integer limit, Integer offset) {
        if (limit == null && offset != null) {
            return " LIMIT " + Long.MAX_VALUE + " OFFSET " + offset;
        }
        return super.limitClause(limit, offset);
    }

    @Override
    public String jdbcUrl(DatabaseConfiguration configuration) {
        return "jdbc:h2:file:" + configuration.getDatabase() + ";MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;NON_KEYWORDS=VALUE";
    }

    @Override
    public String driverClassName() {
        return "org.h2.Driver";
    }

    @Override
    public Map<String, String> dataSourceProperties() {
        return new HashMap<>();
    }

    @Override
    public Map<String, String> connectionProperties() {
        return new HashMap<>();
    }

    /**
     * Unlike MySQL, H2 reads a backslash literally, even in MySQL mode.
     */
    @Override
    public String stringLiteral(String value) {
        return SqlIdentifiers.stringLiteral(value, false);
    }
}
