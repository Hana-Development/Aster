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

public class DeleteRequest implements Executor {

    private final Schema schemaBuilder;

    public DeleteRequest(Schema schemaBuilder) {
        this.schemaBuilder = schemaBuilder;
    }

    @Override
    public int execute(DatabaseConnection databaseConnection, DatabaseConfiguration databaseConfiguration, Logger logger) {
        StringBuilder sql = new StringBuilder("DELETE FROM ").append(schemaBuilder.getTableName());
        schemaBuilder.whereConditions(sql);

        String finalQuery = databaseConfiguration.prepare(sql.toString());
        if (databaseConfiguration.isDebug()) {
            logger.info("Executing SQL: " + finalQuery);
        }

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(finalQuery)) {
            schemaBuilder.applyWhereConditions(preparedStatement, 1);
            int result = preparedStatement.executeUpdate();
            return result;
        } catch (SQLException exception) {
            logger.error("Delete operation failed on table: " + schemaBuilder.getTableName() + " - " + exception.getMessage());
            throw new DatabaseException("delete", schemaBuilder.getTableName(), exception);
        }
    }
}
