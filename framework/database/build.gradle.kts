dependencies {
    api("io.lettuce:lettuce-core:7.9.0.RELEASE")
    api("com.zaxxer:HikariCP:7.1.0")
    api("org.mongodb:mongodb-driver-sync:5.14.0")
    api("org.xerial:sqlite-jdbc:3.54.1.0")
    api("com.mysql:mysql-connector-j:26.10.0")
    api("org.mariadb.jdbc:mariadb-java-client:4.0.0")
    api("org.postgresql:postgresql:42.7.14")
    api("com.h2database:h2:2.5.252")
}

tasks.test {
    // -Daster.test.type=H2 (or POSTGRESQL, MYSQL, ...) runs the SQL tests on that engine
    System.getProperties().filterKeys { it.toString().startsWith("aster.test.") }
        .forEach { (key, value) -> systemProperty(key.toString(), value) }
}
