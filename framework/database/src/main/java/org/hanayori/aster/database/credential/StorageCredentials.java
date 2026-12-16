package org.hanayori.aster.database.credential;

import lombok.Builder;
import lombok.Getter;
import org.hanayori.aster.database.StorageType;

/**
 * <pre>{@code
 * StorageCredentials.builder()
 *     .type(StorageType.MYSQL)
 *     .host("127.0.0.1")
 *     .database("my_plugin")
 *     .user("root")
 *     .password("secret")
 *     .build();
 * }</pre>
 * SQLite and H2 need nothing set (both live in the plugin folder); MongoDB reads only {@code uri} and {@code database}.
 */
@Getter
@Builder
public class StorageCredentials {

    @Builder.Default
    private StorageType type = StorageType.SQLITE;

    @Builder.Default
    private String host = "127.0.0.1";

    /**
     * {@code 0} for the type's default: 5432 for PostgreSQL, 3306 otherwise.
     */
    private int port;

    @Builder.Default
    private String database = "aster_database";

    @Builder.Default
    private String user = "root";

    @Builder.Default
    private String password = "";

    @Builder.Default
    private String uri = "mongodb://localhost:27017";
}
