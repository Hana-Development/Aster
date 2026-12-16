# database

`compileOnly("org.hanayori:aster-database")`

Three layers, pick what you need:

1. **Repositories** (`StorageService`) — store plain Java objects, same code on SQLite, H2, MySQL, MariaDB, PostgreSQL or MongoDB.
2. **SQL** (`SqlService`) — query builder, raw SQL, transactions and migrations.
3. **Redis** (`RedisService`) — key/value and cross-server packets.

All connections are closed automatically after your plugin disables.

## Repositories

```java
public class Profile {            // no-arg constructor, mapped like a config
    String name;
    int level;
    Rank rank = Rank.MEMBER;
    Stats stats = new Stats();    // nested objects, lists, maps -> JSON columns on SQL
    transient int session;        // not stored
}

@Service
public class Profiles {
    private final Repository<UUID, Profile> repo;

    public Profiles(MyPlugin plugin, DatabaseManager databases) {
        StorageService storage = databases.storage(plugin, StorageCredentials.builder()
            .type(StorageType.MYSQL).host("127.0.0.1").database("my_plugin")
            .user("root").password("secret").build());
        this.repo = storage.repository("profiles", Profile.class);
    }
}
```

`Repository<K, T>`:

| Method | Notes |
|--------|-------|
| `find(id)` | `Optional<T>` |
| `findAll()` | |
| `findBy(path, value)` | `path` may be nested: `"stats.kills"`; enums match by name |
| `findTop(path, limit)` | Leaderboards: highest numeric value first, sorted in the database |
| `save(id, value)` | Insert or replace |
| `delete(id)` | `true` if something was deleted |
| `count()` | |

`StorageCredentials` builder defaults: `type=SQLITE`, `host=127.0.0.1`, `port=0` (5432 for PostgreSQL, 3306 otherwise),
`database=aster_database`, `user=root`, `password=""`, `uri=mongodb://localhost:27017`. SQLite and H2 need nothing
(files in the plugin folder); MongoDB reads only `uri` and `database`.

On SQL, each collection is a table with an `_id` column plus one column per field. Columns for newly added fields are
added automatically when the repository opens. Objects/lists/maps use native `JSON` (MySQL/MariaDB), `JSONB`
(PostgreSQL) or text (SQLite/H2).

## SQL

```java
SqlService sql = databases.sql(plugin, DatabaseConfiguration.sqlite(false));
RequestHelper db = sql.getRequests();
```

`DatabaseConfiguration` factories: `sqlite(debug)`, `h2(file, debug)`, `create(user, password, port, host, database[, debug][, DatabaseType])`,
`createMariaDb(...)`, `createPostgreSql(...)`. Tuning: `withPoolSettings`, `withTimeouts`, `withMaxLifetime`, `withProperty`.

### Migrations

```java
public class CreateUsers extends Migration {
    @Override public void up() {
        create("users", s -> {
            s.autoIncrementBigInt("id");
            s.string("name", 100).unique();
            s.integer("age");
            s.bool("active").defaultValue(true);
            s.timestamps();
        });
        index("users", "name");
    }
    @Override public void down() { drop("users"); }
}

sql.migrate(new CreateUsers(), new AddEmail());
```

Inside a migration: `create(table, consumer|templateClass)`, `modify`, `createOrAlter`, `index`, `drop`.
Applied migrations are tracked in a table; `MigrationManager.rollback(...)` runs `down()` (migrations without `down` can't be rolled back).

Column types on `Schema`: `autoIncrement`, `autoIncrementBigInt`, `integer`, `bigInt`, `decimal`, `bool`, `string(name, length)`,
`text`, `longText`, `json`, `uuid`, `blob`, `date`, `timestamp`, `timestamps`, `createdAt`, `updatedAt`, `enumType`.
Modifiers: `nullable`, `defaultValue`, `defaultCurrentTimestamp`, `unique`, `primary`, `foreignKey`.

### Queries

```java
db.insert("users", s -> { s.string("name", "Alex"); s.integer("age", 20); });
int id = db.insertAndGetKey("users", s -> s.string("name", "Sam"));

List<User> adults = db.select("users", User.class, s -> {
    s.where("age", ">=", 18);
    s.orderByDesc("age");
    s.limit(10);
});

db.update("users", s -> { s.increment("age", 1); s.where("name", "Alex"); });
db.deleteAndCount("users", s -> s.where("age", "<", 30).orWhere("age", ">", 35));
long n = db.count("users", s -> s.whereLike("name", "A%"));
boolean any = db.exists("users", s -> s.whereNull("email"));
```

Where clauses: `where`, `orWhere`, grouped `where(s -> ...)`, `whereIn/NotIn`, `whereBetween/NotBetween`,
`whereLike/NotLike`, `whereNull/NotNull` (and `or*` variants). Also `innerJoin/leftJoin/rightJoin/fullJoin`, `groupBy`,
`having`, `distinct`, `offset`.

`RequestHelper` also has: `upsert`, `*Multiple` batch variants, `*AndCount`, `sum/max/min/avg`, `selectAll`,
`execute(sql, params...)`, `query(sql, RowMapper, params...)`, `inTransaction(callback)`. `setStrictReads(true)` fails
on unmapped columns.

Entity classes for `select(table, Class, ...)` map columns by field name; use `@Column("name", primary = ...)` to
rename and `@TransientField` to skip.

`AsyncRequestHelper(requestHelper[, threads|executor])` wraps every call in a `CompletableFuture`; call `shutdown()` when done.

## Redis

```java
RedisService redis = redisManager.create(plugin, RedisCredentials.builder()
    .host("127.0.0.1").channel("my_network:channel").password("secret").build());

redis.set("key", "value", 60);            // async, expires in 60 s
redis.get("key").thenAccept(...);

redis.registerPacket(KickPacket.class);
redis.startListening();
redis.sendPacket(new KickPacket(uuid));
```

Packets extend `RedisPacket` (no-arg constructor):

```java
public class KickPacket extends RedisPacket {
    UUID uuid;
    public String getPacketId() { return "kick"; }
    public void write(ByteArrayDataOutput out) { out.writeUTF(uuid.toString()); }
    public void read(ByteArrayDataInput in) { uuid = UUID.fromString(in.readUTF()); }
    public void execute() { /* runs on every server on the channel */ }
}
```

Servers sharing a `channel` receive each other's packets. `RedisCredentials` defaults: `host=127.0.0.1`, `port=6379`,
`channel=hana_network:channel`, no username/password.
