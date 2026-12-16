package org.hanayori.aster.database;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.hanayori.aster.config.Mapper;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Entities of one type, the same way on every {@link StorageType}. An entity is any class with a no-arg
 * constructor, mapped like a config.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class Repository<K, T> {

    private final Backend backend;
    private final Mapper mapper;
    private final String collection;
    private final Class<T> type;

    public Optional<T> find(@NotNull K id) {
        return Optional.ofNullable(this.backend.find(this.collection, id.toString())).map(this::read);
    }

    public List<T> findAll() {
        return this.backend.findAll(this.collection).stream().map(this::read).toList();
    }

    /**
     * @param path  a field name, with dots for nested fields, e.g. {@code "stats.kills"}
     * @param value compared with the stored value as it was serialized, so an enum matches its name
     */
    public List<T> findBy(@NotNull String path, @NotNull Object value) {
        Object serialized = this.mapper.serialize(value);
        if (!(serialized instanceof String || serialized instanceof Number || serialized instanceof Boolean)) {
            throw new IllegalArgumentException("findBy needs a value that serializes to a String, Number or Boolean");
        }
        return this.backend.findBy(this.collection, path, serialized).stream().map(this::read).toList();
    }

    /**
     * Sorted and limited by the database, for leaderboards.
     *
     * @param path  a numeric field, with dots for nested fields, e.g. {@code "stats.kills"} or {@code "ratings.UHC"}
     * @param limit how many entities at most
     * @return highest value first; entities without a number at {@code path} are left out
     */
    public List<T> findTop(@NotNull String path, int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("findTop needs a limit of at least 1");
        }
        return this.backend.findTop(this.collection, path, limit).stream().map(this::read).toList();
    }

    /**
     * Inserts or replaces the entity.
     */
    public void save(@NotNull K id, @NotNull T value) {
        this.backend.save(this.collection, id.toString(), this.mapper.serializeFields(value));
    }

    /**
     * @return whether an entity was deleted
     */
    public boolean delete(@NotNull K id) {
        return this.backend.delete(this.collection, id.toString());
    }

    public long count() {
        return this.backend.count(this.collection);
    }

    private T read(Map<String, Object> document) {
        return this.mapper.convert(document, this.type);
    }
}
