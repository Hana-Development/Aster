package org.hanayori.aster.database.sql;

import org.hanayori.aster.database.sql.logger.Logger;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Unpooled PostgreSQL connection. Prefer {@link HikariDatabaseConnection} with
 * {@code DatabaseType.POSTGRESQL} on a server.
 */
public class PostgreSqlConnection extends DatabaseConnection {

    public PostgreSqlConnection(DatabaseConfiguration databaseConfiguration, Logger logger) {
        super(databaseConfiguration, logger);
    }

    @Override
    public Connection connectToDatabase() throws SQLException {
        return this.openDriverConnection();
    }
}
