package org.hanayori.aster.database;

import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.DatabaseConnection;
import org.hanayori.aster.database.sql.HikariDatabaseConnection;
import org.hanayori.aster.database.sql.MigrationManager;
import org.hanayori.aster.database.sql.RequestHelper;
import org.hanayori.aster.database.sql.SqliteConnection;
import org.hanayori.aster.database.sql.database.DatabaseType;
import org.hanayori.aster.database.sql.database.Migration;
import org.hanayori.aster.database.sql.logger.JULogger;
import org.hanayori.aster.database.sql.logger.Logger;

import java.io.File;

/**
 * One plugin's SQL database: SQLite in the plugin's data folder, an embedded H2 file, or a pooled MySQL, MariaDB or PostgreSQL server.
 */
@Getter
public class SqlService implements AutoCloseable {

    private final DatabaseConnection connection;
    private final RequestHelper requests;
    private final MigrationManager migrations = new MigrationManager();
    private final Logger logger;

    SqlService(JavaPlugin plugin, DatabaseConfiguration configuration) {
        this(configuration, plugin.getDataFolder(), JULogger.from(plugin.getLogger()));
    }

    SqlService(DatabaseConfiguration configuration, File folder, Logger logger) {
        this.logger = logger;
        this.connection = configuration.getDatabaseType() == DatabaseType.SQLITE
            ? new SqliteConnection(configuration, folder, logger)
            : new HikariDatabaseConnection(configuration, logger);
        this.requests = new RequestHelper(this.connection, logger);
    }

    /**
     * Registers the migrations and applies the ones not applied yet, in order.
     */
    public void migrate(Migration... migrations) {
        for (Migration migration : migrations) {
            this.migrations.registerMigration(migration);
        }
        this.migrations.execute(this.connection, this.logger);
    }

    @Override
    public void close() {
        this.connection.disconnect();
    }
}
