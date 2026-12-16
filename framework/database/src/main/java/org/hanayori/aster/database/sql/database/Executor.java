package org.hanayori.aster.database.sql.database;

import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.DatabaseConnection;
import org.hanayori.aster.database.sql.logger.Logger;

public interface Executor {

    /**
     * Executes a database request using the given database connection, database configuration and logger.
     *
     * @param databaseConnection    the database connection to use
     * @param databaseConfiguration the database configuration to use
     * @param logger                the logger to use
     * @return the number of rows affected by the query
     */
    int execute(DatabaseConnection databaseConnection, DatabaseConfiguration databaseConfiguration, Logger logger);

}
