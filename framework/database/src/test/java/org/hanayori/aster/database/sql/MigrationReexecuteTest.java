package org.hanayori.aster.database.sql;

import org.hanayori.aster.database.sql.database.Migration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * {@link MigrationManager#execute} can run more than once in the same JVM, for example on two
 * databases. Each run used to register every schema again, so an index was created twice.
 */
public class MigrationReexecuteTest {

    private final MigrationManager migrationManager = new MigrationManager();

    @TempDir
    File folder;

    private static class IndexedMigration extends Migration {
        @Override
        public void up() {
            this.create("test_reexecute", table -> {
                table.string("name", 32).primary();
                table.bigInt("score");
            });
            this.index("test_reexecute", "score");
        }
    }

    private void execute(String fileName) {
        DatabaseConfiguration configuration = DatabaseConfiguration.sqlite(false);
        SqliteConnection connection = new SqliteConnection(configuration, this.folder, message -> {
        });
        connection.setFileName(fileName);
        migrationManager.execute(connection, message -> {
        });
    }

    @Test
    public void migrationsRunOnTwoDatabases() {
        IndexedMigration migration = new IndexedMigration();
        migrationManager.registerMigration(migration);
        try {
            assertDoesNotThrow(() -> this.execute("first.db"));
            assertDoesNotThrow(() -> this.execute("second.db"));
            assertDoesNotThrow(() -> this.execute("first.db"));
        } finally {
            migrationManager.getMigrations().remove(migration);
        }
    }
}
