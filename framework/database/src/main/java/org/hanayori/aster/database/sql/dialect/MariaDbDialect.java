package org.hanayori.aster.database.sql.dialect;

import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.database.DatabaseType;

import java.util.Map;

public class MariaDbDialect extends MySqlDialect {

    @Override
    public DatabaseType getType() {
        return DatabaseType.MARIADB;
    }

    @Override
    public String jdbcUrl(DatabaseConfiguration configuration) {
        return "jdbc:mariadb://" + configuration.getHost() + ":" + configuration.getPort() + "/" + configuration.getDatabase();
    }

    @Override
    public String driverClassName() {
        return "org.mariadb.jdbc.Driver";
    }

    @Override
    public Map<String, String> dataSourceProperties() {
        return commonProperties();
    }
}
