package org.hanayori.aster.database;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.ToNumberPolicy;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.Mapper;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;
import org.hanayori.aster.database.sql.DatabaseConfiguration;
import org.hanayori.aster.database.sql.database.DatabaseType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SqlRepositoryTest {

    public enum Rank {MEMBER, VIP}

    public static class Stats {
        int kills;
        double ratio;
        String title = "Rookie";
        boolean hidden;
    }

    public static class Profile {
        String name;
        UUID friend;
        int level;
        long coins;
        double balance;
        boolean online;
        Rank rank = Rank.MEMBER;
        Stats stats = new Stats();
        List<String> tags = new ArrayList<>();
        Map<String, Integer> ratings = new HashMap<>();
        String nickname;
    }

    public static class ProfileV2 extends Profile {
        int prestige = 7;
    }

    public static class Cached extends Profile {
        transient int session = 1;
    }

    @TempDir
    File folder;

    private final Mapper mapper = new Mapper(List.of());
    private final Gson gson = new GsonBuilder().setObjectToNumberStrategy(ToNumberPolicy.LONG_OR_DOUBLE).create();
    private final List<SqlBackend> open = new ArrayList<>();

    private SqlBackend backend() {
        return this.backend(this.mapper);
    }

    private SqlBackend backend(Mapper mapper) {
        SqlService service = new SqlService(this.configuration(), this.folder, message -> {
        });
        if (this.open.isEmpty()) {
            // a server keeps the table between tests
            try (Connection connection = service.getConnection().getConnection(); Statement statement = connection.createStatement()) {
                statement.execute("DROP TABLE IF EXISTS profiles");
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        }
        SqlBackend backend = new SqlBackend(service, mapper, this.gson);
        this.open.add(backend);
        return backend;
    }

    // -Daster.test.type=H2 / MYSQL / MARIADB / POSTGRESQL, servers with aster.test.host/port/user/password/database
    private DatabaseConfiguration configuration() {
        DatabaseType type = DatabaseType.valueOf(System.getProperty("aster.test.type", "SQLITE").toUpperCase(Locale.ROOT));
        return switch (type) {
            case SQLITE -> DatabaseConfiguration.sqlite(false);
            case H2 -> DatabaseConfiguration.h2(new File(this.folder, "database"), false);
            default -> new DatabaseConfiguration(System.getProperty("aster.test.user", "aster"),
                System.getProperty("aster.test.password", "aster"),
                Integer.parseInt(System.getProperty("aster.test.port", type == DatabaseType.POSTGRESQL ? "5432" : "3306")),
                System.getProperty("aster.test.host", "localhost"), System.getProperty("aster.test.database", "aster"), false, type);
        };
    }

    private <T> Repository<UUID, T> repository(SqlBackend backend, Class<T> type) {
        return this.repository(backend, this.mapper, type);
    }

    private <T> Repository<UUID, T> repository(SqlBackend backend, Mapper mapper, Class<T> type) {
        backend.prepare("profiles", type);
        return new Repository<>(backend, mapper, "profiles", type);
    }

    /** Stores a UUID as its two halves, so it no longer fits a key column. */
    public static class SplitUuidSerializer implements Serializer<UUID> {

        @Override
        public Class<UUID> type() {
            return UUID.class;
        }

        @Override
        public void serialize(UUID value, SerializationData data) {
            data.add("most", value.getMostSignificantBits());
            data.add("least", value.getLeastSignificantBits());
        }

        @Override
        public UUID deserialize(DeserializationData data) {
            return new UUID(data.get("most", Long.class), data.get("least", Long.class));
        }
    }

    @AfterEach
    void close() {
        this.open.forEach(SqlBackend::close);
    }

    private static Profile profile(String name) {
        Profile profile = new Profile();
        profile.name = name;
        profile.friend = UUID.randomUUID();
        profile.level = 12;
        profile.coins = 5_000_000_000L;
        profile.balance = 12.5;
        profile.online = true;
        profile.rank = Rank.VIP;
        profile.stats.kills = 100;
        profile.stats.ratio = 1.5;
        profile.tags.add("builder");
        return profile;
    }

    @Test
    void roundTripsEveryKindOfField() {
        Repository<UUID, Profile> profiles = this.repository(this.backend(), Profile.class);
        UUID id = UUID.randomUUID();
        Profile saved = profile("Steve");
        profiles.save(id, saved);

        Profile found = profiles.find(id).orElseThrow();
        assertEquals("Steve", found.name);
        assertEquals(saved.friend, found.friend);
        assertEquals(12, found.level);
        assertEquals(5_000_000_000L, found.coins);
        assertEquals(12.5, found.balance);
        assertTrue(found.online);
        assertEquals(Rank.VIP, found.rank);
        assertEquals(100, found.stats.kills);
        assertEquals(1.5, found.stats.ratio);
        assertEquals(List.of("builder"), found.tags);
        assertNull(found.nickname);
    }

    @Test
    void saveReplacesAndDeleteRemoves() {
        Repository<UUID, Profile> profiles = this.repository(this.backend(), Profile.class);
        UUID id = UUID.randomUUID();
        profiles.save(id, profile("Steve"));
        profiles.save(id, profile("Alex"));
        profiles.save(UUID.randomUUID(), profile("Bob"));

        assertEquals(2, profiles.count());
        assertEquals("Alex", profiles.find(id).orElseThrow().name);
        assertTrue(profiles.delete(id));
        assertFalse(profiles.delete(id));
        assertEquals(1, profiles.findAll().size());
    }

    @Test
    void findsByColumnAndNestedPath() {
        Repository<UUID, Profile> profiles = this.repository(this.backend(), Profile.class);
        Profile member = profile("Steve");
        member.rank = Rank.MEMBER;
        member.online = false;
        member.stats.kills = 3;
        profiles.save(UUID.randomUUID(), member);
        profiles.save(UUID.randomUUID(), profile("Alex"));

        assertEquals("Alex", profiles.findBy("rank", Rank.VIP).getFirst().name);
        assertEquals("Steve", profiles.findBy("online", false).getFirst().name);
        assertEquals("Alex", profiles.findBy("stats.kills", 100).getFirst().name);
        assertEquals(2, profiles.findBy("level", 12L).size());

        // nested values match by JSON type: numbers numerically, strings and booleans exactly
        assertEquals("Alex", profiles.findBy("stats.kills", 100.0).getFirst().name);
        assertTrue(profiles.findBy("stats.kills", "100").isEmpty());
        assertEquals(2, profiles.findBy("stats.ratio", 1.5).size());
        assertEquals(2, profiles.findBy("stats.title", "Rookie").size());
        assertTrue(profiles.findBy("stats.title", "rookie").isEmpty());
        assertEquals(2, profiles.findBy("stats.hidden", false).size());
        assertTrue(profiles.findBy("stats.hidden", "false").isEmpty());
        assertTrue(profiles.findBy("stats.missing", 1).isEmpty());
        assertTrue(profiles.findBy("name.inner", "x").isEmpty());
        assertTrue(profiles.findBy("unknown", "x").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> profiles.findBy("stats.x'y", 1));
    }

    @Test
    void customSerializerOnKeyTypeGetsJsonColumn() {
        Mapper mapper = new Mapper(List.of(new SplitUuidSerializer()));
        Repository<UUID, Profile> profiles = this.repository(this.backend(mapper), mapper, Profile.class);
        UUID id = UUID.randomUUID();
        Profile saved = profile("Steve");
        profiles.save(id, saved);

        assertEquals(saved.friend, profiles.find(id).orElseThrow().friend);
        assertEquals("Steve", profiles.findBy("friend.most", saved.friend.getMostSignificantBits()).getFirst().name);
    }

    @Test
    void findsTopByColumnAndNestedPath() {
        Repository<UUID, Profile> profiles = this.repository(this.backend(), Profile.class);
        int[][] data = {{5, 10, 1200}, {30, 20, -1}, {12, 30, 900}, {8, 40, 1500}};
        for (int[] row : data) {
            Profile profile = profile("p" + row[0]);
            profile.level = row[0];
            profile.stats.kills = row[1];
            if (row[2] >= 0) {
                profile.ratings.put("UHC", row[2]);
            }
            profiles.save(UUID.randomUUID(), profile);
        }

        assertEquals(List.of("p30", "p12"), profiles.findTop("level", 2).stream().map(p -> p.name).toList());
        assertEquals(List.of("p8", "p12", "p30", "p5"), profiles.findTop("stats.kills", 10).stream().map(p -> p.name).toList());
        // p30 has no UHC rating, so it is left out
        assertEquals(List.of("p8", "p5", "p12"), profiles.findTop("ratings.UHC", 10).stream().map(p -> p.name).toList());
        assertEquals(1500, profiles.findTop("ratings.UHC", 1).getFirst().ratings.get("UHC"));
        assertTrue(profiles.findTop("ratings.SG", 10).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> profiles.findTop("name", 10));
        assertThrows(IllegalArgumentException.class, () -> profiles.findTop("ratings.x'y", 10));
        assertThrows(IllegalArgumentException.class, () -> profiles.findTop("level.x", 10));
    }

    @Test
    void addsColumnsForNewFields() {
        UUID id = UUID.randomUUID();
        this.repository(this.backend(), Profile.class).save(id, profile("Steve"));

        Repository<UUID, ProfileV2> upgraded = this.repository(this.backend(), ProfileV2.class);
        ProfileV2 found = upgraded.find(id).orElseThrow();
        assertEquals("Steve", found.name);
        assertEquals(7, found.prestige);

        found.prestige = 9;
        upgraded.save(id, found);
        assertEquals(9, upgraded.find(id).orElseThrow().prestige);
    }

    @Test
    void excludedFieldIsNotSaved() {
        Repository<UUID, Cached> cached = this.repository(this.backend(), Cached.class);
        UUID id = UUID.randomUUID();
        Cached value = new Cached();
        value.session = 42;
        cached.save(id, value);
        assertEquals(1, cached.find(id).orElseThrow().session);
    }
}
