package org.hanayori.aster.database;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Stores documents: the serialized fields of an entity, keyed by field name.
 */
interface Backend {

    void prepare(String collection, Class<?> type);

    @Nullable Map<String, Object> find(String collection, String id);

    List<Map<String, Object>> findAll(String collection);

    /**
     * @param path  a field name, dots for nested fields
     * @param value a String, Number or Boolean
     */
    List<Map<String, Object>> findBy(String collection, String path, Object value);

    /**
     * @param path a field name, dots for nested fields; must hold a number to be ranked
     * @return up to {@code limit} documents, highest value first; documents without a number there are left out
     */
    List<Map<String, Object>> findTop(String collection, String path, int limit);

    void save(String collection, String id, Map<String, Object> document);

    boolean delete(String collection, String id);

    long count(String collection);

    void close();
}
