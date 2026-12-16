package org.hanayori.aster.database.sql.requests;

import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.DatabaseConnection;
import org.hanayori.aster.database.sql.conditions.ColumnDefinition;
import org.hanayori.aster.database.sql.database.Executor;
import org.hanayori.aster.database.sql.database.Schema;
import org.hanayori.aster.database.sql.exceptions.DatabaseException;
import org.hanayori.aster.database.sql.logger.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class InsertAllRequest implements Executor {

    private final Schema schema;
    private final String toTableName;

    public InsertAllRequest(Schema schema, String toTableName) {
        this.schema = schema;
        this.toTableName = toTableName;
    }

    @Override
    public int execute(DatabaseConnection databaseConnection, DatabaseConfiguration databaseConfiguration, Logger logger) {

        StringBuilder insertBuilder = new StringBuilder("INSERT INTO " + this.toTableName + " (");
        StringBuilder columns = new StringBuilder();

        int columnIndex = 0;
        for (ColumnDefinition columnDefinition : this.schema.getColumns()) {
            // Skip auto-increment columns
            if (columnDefinition.isAutoIncrement()) {
                continue;
            }

            if (columnIndex > 0) {
                columns.append(",");
            }
            columns.append(columnDefinition.getSafeName());
            columnIndex++;
        }

        insertBuilder.append(columns).append(") ");

        insertBuilder.append("SELECT ").append(columns);
        insertBuilder.append(" FROM ");
        insertBuilder.append(this.schema.getTableName());

        String insertQuery = databaseConfiguration.prepare(insertBuilder.toString());

        if (databaseConfiguration.isDebug()) {
            logger.info("Executing SQL: " + insertQuery);
        }

        try (Connection connection = databaseConnection.getConnection(); PreparedStatement preparedStatement = connection.prepareStatement(insertQuery)) {
            preparedStatement.executeUpdate();
        } catch (SQLException exception) {
            logger.error("Insert all operation failed from table: " + this.schema.getTableName() + " to table: " + this.toTableName + " - " + exception.getMessage());
            throw new DatabaseException("insertAll", this.toTableName, exception);
        }

        return 0;
    }
}
