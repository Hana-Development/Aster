package org.hanayori.aster.config;

public interface Serializer<T> {

    Class<T> type();

    /**
     * Writes {@code value} as keys with {@link SerializationData#add}, or as one value with {@link SerializationData#setValue}.
     */
    void serialize(T value, SerializationData data);

    T deserialize(DeserializationData data);
}
