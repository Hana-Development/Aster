package org.hanayori.aster.database.sql.requests;

import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.DatabaseConnection;
import org.hanayori.aster.database.sql.conditions.ColumnDefinition;
import org.hanayori.aster.database.sql.database.Executor;
import org.hanayori.aster.database.sql.database.Schema;
import org.hanayori.aster.database.sql.database.StatementBinder;
import org.hanayori.aster.database.sql.exceptions.DatabaseException;
import org.hanayori.aster.database.sql.logger.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class InsertBatchRequest implements Executor {

    private final List<Schema> schemas;

    public InsertBatchRequest(List<Schema> schemas) {
        this.schemas = schemas;
    }

    /**
     * Inserts every row in a single statement.
     *
     * @return the first generated key when the table has an auto-increment column, otherwise the
     * number of inserted rows
     */
    @Override
    public int execute(DatabaseConnection databaseConnection, DatabaseConfiguration databaseConfiguration, Logger logger) {

        if (schemas.isEmpty()) {
            return 0;
        }

        Schema firstSchema = schemas.get(0);

        List<String> columnNames = new ArrayList<>();
        for (ColumnDefinition column : firstSchema.getColumns()) {
            if (!column.isAutoIncrement()) {
                columnNames.add(column.getSafeName());
            }
        }

        List<Object> values = new ArrayList<>();
        List<String> rows = new ArrayList<>();
        for (Schema schema : schemas) {
            List<String> rowPlaceholders = new ArrayList<>();
            for (ColumnDefinition column : schema.getColumns()) {
                if (!column.isAutoIncrement()) {
                    rowPlaceholders.add(column.insertPlaceholder(values));
                }
            }
            rows.add("(" + String.join(", ", rowPlaceholders) + ")");
        }

        String finalQuery = databaseConfiguration.prepare("INSERT INTO " + firstSchema.getTableName() + " (" + String.join(", ", columnNames) + ") VALUES " + String.join(", ", rows));

        if (databaseConfiguration.isDebug()) {
            logger.info("Executing SQL: " + finalQuery);
        }

        try (Connection connection = databaseConnection.getConnection();
             PreparedStatement preparedStatement = databaseConfiguration.getDialect().prepareInsert(connection, finalQuery, firstSchema)) {

            int index = 1;
            for (Object value : values) {
                StatementBinder.bind(preparedStatement, index++, value);
            }

            int updatedRows = preparedStatement.executeUpdate();
            int generatedKey = InsertRequest.readGeneratedKey(preparedStatement);
            return generatedKey != 0 ? generatedKey : updatedRows;
        } catch (SQLException exception) {
            logger.error("Insert batch operation failed on table: " + firstSchema.getTableName() + " - " + exception.getMessage());
            throw new DatabaseException("insertBatch", firstSchema.getTableName(), exception);
        }
    }
}
