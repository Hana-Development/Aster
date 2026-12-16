package org.hanayori.aster.config;

import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DeserializationData {

    private final Object data;
    private final Mapper mapper;

    DeserializationData(Object data, Mapper mapper) {
        this.data = data;
        this.mapper = mapper;
    }

    public boolean has(String key) {
        return this.map().containsKey(key);
    }

    /**
     * @return the key converted to {@code type}, {@code null} if missing
     */
    public <T> @Nullable T get(String key, Class<T> type) {
        return this.mapper.convert(this.map().get(key), type);
    }

    public <K, V> @Nullable Map<K, V> getAsMap(String key, Class<K> keyType, Class<V> valueType) {
        Map<?, ?> raw = (Map<?, ?>) this.map().get(key);
        if (raw == null) {
            return null;
        }
        Map<K, V> map = new LinkedHashMap<>();
        raw.forEach((k, v) -> map.put(this.mapper.convert(k, keyType), this.mapper.convert(v, valueType)));
        return map;
    }

    /**
     * @return the value written with {@link SerializationData#setValue}, as {@code type}
     */
    public <T> @Nullable T getValue(Class<T> type) {
        return this.mapper.convert(this.data, type);
    }

    private Map<?, ?> map() {
        if (!(this.data instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Expected keys, got " + this.data);
        }
        return map;
    }
}
