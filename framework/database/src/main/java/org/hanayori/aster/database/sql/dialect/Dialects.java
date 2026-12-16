package org.hanayori.aster.database.sql.dialect;

import org.hanayori.aster.database.sql.database.DatabaseType;

/**
 * Shared dialect instances, one per {@link DatabaseType}.
 */
public final class Dialects {

    private static final Dialect MYSQL = new MySqlDialect();
    private static final Dialect MARIADB = new MariaDbDialect();
    private static final Dialect SQLITE = new SqliteDialect();
    private static final Dialect POSTGRESQL = new PostgreSqlDialect();
    private static final Dialect H2 = new H2Dialect();

    private Dialects() {
    }

    public static Dialect of(DatabaseType databaseType) {
        if (databaseType == null) {
            return MYSQL;
        }
        switch (databaseType) {
            case MARIADB:
                return MARIADB;
            case SQLITE:
                return SQLITE;
            case POSTGRESQL:
                return POSTGRESQL;
            case H2:
                return H2;
            case MYSQL:
            default:
                return MYSQL;
        }
    }
}
