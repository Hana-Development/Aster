package org.hanayori.aster.config;

import lombok.Setter;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public final class SerializationData {

    private final Map<String, Object> map = new LinkedHashMap<>();

    /**
     * Writes a single value (e.g. a String) instead of keys.
     */
    @Setter
    private @Nullable Object value;

    SerializationData() {
    }

    /**
     * @param value any type the mapper knows, serialized in turn
     */
    public void add(String key, @Nullable Object value) {
        this.map.put(key, value);
    }

    Object result() {
        return this.value != null ? this.value : this.map;
    }
}
