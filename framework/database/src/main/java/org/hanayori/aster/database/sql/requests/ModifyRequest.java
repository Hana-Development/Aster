package org.hanayori.aster.database.sql.requests;

import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.DatabaseConnection;
import org.hanayori.aster.database.sql.SchemaBuilder;
import org.hanayori.aster.database.sql.database.Executor;
import org.hanayori.aster.database.sql.database.Schema;
import org.hanayori.aster.database.sql.database.SchemaType;
import org.hanayori.aster.database.sql.exceptions.DatabaseException;
import org.hanayori.aster.database.sql.logger.Logger;

import java.sql.SQLException;

public class ModifyRequest implements Executor {

    private final Schema schema;

    public ModifyRequest(Schema schema) {
        this.schema = schema;
    }

    @Override
    public int execute(DatabaseConnection databaseConnection, DatabaseConfiguration databaseConfiguration, Logger logger) {

        String tmpTableName = schema.getTableName() + "_tmp";
        Schema tmpSchema = SchemaBuilder.copy(tmpTableName, SchemaType.CREATE, schema);

        try {
            tmpSchema.execute(databaseConnection, logger);
        } catch (SQLException exception) {
            logger.error("Modify table operation failed on table: " + schema.getTableName() + " - Failed to create temporary table - " + exception.getMessage());
            throw new DatabaseException("modify", schema.getTableName(), exception);
        }

        Executor executor = new InsertAllRequest(schema, tmpTableName);
        executor.execute(databaseConnection, databaseConfiguration, logger);

        executor = new DropTableRequest(schema);
        executor.execute(databaseConnection, databaseConfiguration, logger);

        executor = new RenameExecutor(SchemaBuilder.rename(tmpTableName, schema.getTableName()));
        executor.execute(databaseConnection, databaseConfiguration, logger);

        return 0;
    }

}
