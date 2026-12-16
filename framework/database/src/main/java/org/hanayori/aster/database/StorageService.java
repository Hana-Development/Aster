package org.hanayori.aster.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.ToNumberPolicy;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.config.Mapper;
import org.hanayori.aster.database.credential.StorageCredentials;
import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.database.DatabaseType;

import java.io.File;
import java.util.logging.Level;
import java.util.regex.Pattern;

public class StorageService implements AutoCloseable {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,64}");

    private final JavaPlugin plugin;
    private final Backend backend;
    private final Mapper mapper;

    StorageService(JavaPlugin plugin, StorageCredentials credentials, Mapper mapper) {
        this.plugin = plugin;
        this.mapper = mapper;
        Gson gson = new GsonBuilder().setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE).create();
        this.backend = credentials.getType() == StorageType.MONGODB
            ? new MongoBackend(credentials)
            : new SqlBackend(new SqlService(plugin, configuration(plugin, credentials)), mapper, gson);
    }

    /**
     * Opens the collection, creating its table on SQL and adding columns for fields added since.
     */
    public <K, T> Repository<K, T> repository(String collection, Class<T> type) {
        if (!NAME.matcher(collection).matches()) {
            throw new IllegalArgumentException("Invalid collection name '" + collection + "': use letters, digits and underscores");
        }
        this.backend.prepare(collection, type);
        return new Repository<>(this.backend, this.mapper, collection, type);
    }

    @Override
    public void close() {
        try {
            this.backend.close();
        } catch (RuntimeException e) {
            this.plugin.getLogger().log(Level.WARNING, "Failed to close storage", e);
        }
    }

    private static DatabaseConfiguration configuration(JavaPlugin plugin, StorageCredentials credentials) {
        DatabaseType type = DatabaseType.valueOf(credentials.getType().name());
        if (type == DatabaseType.SQLITE) {
            return DatabaseConfiguration.sqlite(false);
        }
        if (type == DatabaseType.H2) {
            // credentials' user, not "sa": files made by older Aster were created with it
            return DatabaseConfiguration.h2(new File(plugin.getDataFolder(), "database"), credentials.getUser(),
                credentials.getPassword(), false);
        }
        int port = credentials.getPort() != 0 ? credentials.getPort() : type == DatabaseType.POSTGRESQL ? 5432 : 3306;
        return DatabaseConfiguration.create(credentials.getUser(), credentials.getPassword(), port, credentials.getHost(),
            credentials.getDatabase(), type);
    }
}
