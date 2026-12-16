package org.hanayori.aster.database.sql.requests;

import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.DatabaseConnection;
import org.hanayori.aster.database.sql.database.Executor;
import org.hanayori.aster.database.sql.database.Schema;
import org.hanayori.aster.database.sql.exceptions.DatabaseException;
import org.hanayori.aster.database.sql.logger.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class RenameExecutor implements Executor {

    private final Schema schema;

    public RenameExecutor(Schema schema) {
        this.schema = schema;
    }

    @Override
    public int execute(DatabaseConnection databaseConnection, DatabaseConfiguration databaseConfiguration, Logger logger) {

        StringBuilder alterTableSQL = new StringBuilder("ALTER TABLE ");
        alterTableSQL.append(this.schema.getTableName());
        alterTableSQL.append(" RENAME TO ");
        alterTableSQL.append(this.schema.getNewTableName());

        String finalQuery = databaseConfiguration.prepare(alterTableSQL.toString());
        if (databaseConfiguration.isDebug()) {
            logger.info("Executing SQL: " + finalQuery);
        }

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(finalQuery)) {
            preparedStatement.execute();
            return preparedStatement.getUpdateCount();
        } catch (SQLException exception) {
            logger.error("Rename table operation failed: " + this.schema.getTableName() + " to " + this.schema.getNewTableName() + " - " + exception.getMessage());
            throw new DatabaseException("rename", this.schema.getTableName(), exception);
        }
    }
}
