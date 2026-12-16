package org.hanayori.aster.config;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.ConfigurationSerialization;
import org.hanayori.aster.component.ComponentContainer;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodType;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Mapper {

    private static final ClassValue<List<Field>> FIELDS = new ClassValue<>() {
        @Override
        protected List<Field> computeValue(Class<?> type) {
            List<Field> fields = type.getSuperclass() == null ? new ArrayList<>() : new ArrayList<>(fields(type.getSuperclass()));
            for (Field field : type.getDeclaredFields()) {
                int modifiers = field.getModifiers();
                if (!Modifier.isStatic(modifiers) && !Modifier.isTransient(modifiers) && !field.isSynthetic()) {
                    field.setAccessible(true);
                    fields.add(field);
                }
            }
            return List.copyOf(fields);
        }
    };

    private final List<Serializer<?>> serializers;
    private final KeyStyle keyStyle;

    /**
     * @param serializers checked in order, so put overrides first
     */
    public Mapper(List<? extends Serializer<?>> serializers) {
        this(serializers, KeyStyle.CAMEL_CASE);
    }

    /**
     * @param serializers checked in order, so put overrides first
     * @param keyStyle    how field names are written as keys
     */
    public Mapper(List<? extends Serializer<?>> serializers, KeyStyle keyStyle) {
        this.serializers = List.copyOf(serializers);
        this.keyStyle = keyStyle;
    }

    /**
     * @return this mapper writing field names as {@code keyStyle}
     */
    public Mapper withKeyStyle(KeyStyle keyStyle) {
        return keyStyle == this.keyStyle ? this : new Mapper(this.serializers, keyStyle);
    }

    /**
     * @return the key {@code field} is stored under
     */
    public String key(Field field) {
        return this.keyStyle.apply(field.getName());
    }

    /**
     * @return a mapper with {@code extra} plus every {@code @Service} serializer, the plugin's before Aster's,
     * creating the ones not created yet
     */
    @SuppressWarnings("rawtypes")
    public static Mapper of(ComponentContainer container, List<? extends Serializer<?>> extra) {
        List<Serializer<?>> serializers = new ArrayList<>(extra);
        List<Serializer> components = container.createAll(Serializer.class);
        for (int i = components.size() - 1; i >= 0; i--) {
            serializers.add(components.get(i));
        }
        return new Mapper(serializers);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public @Nullable Object serialize(@Nullable Object value) {
        if (value == null || value instanceof String || value instanceof Number || value instanceof Boolean) {
            return value;
        }

        Serializer serializer = this.serializerFor(value.getClass());
        if (serializer != null) {
            SerializationData data = new SerializationData();
            serializer.serialize(value, data);
            return this.serialize(data.result());
        }
        if (value instanceof Character || value instanceof UUID) {
            return value.toString();
        }
        switch (value) {
            case Enum<?> constant -> {
                return constant.name();
            }
            case ConfigurationSerializable serializable -> {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put(ConfigurationSerialization.SERIALIZED_TYPE_KEY, ConfigurationSerialization.getAlias(serializable.getClass()));
                serializable.serialize().forEach((key, child) -> map.put(key, this.serialize(child)));
                return map;
            }
            case Collection<?> collection -> {
                List<Object> list = new ArrayList<>(collection.size());
                collection.forEach(element -> list.add(this.serialize(element)));
                return list;
            }
            default -> {
            }
        }
        if (value.getClass().isArray()) {
            int length = Array.getLength(value);
            List<Object> list = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                list.add(this.serialize(Array.get(value, i)));
            }
            return list;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, child) -> result.put(String.valueOf(this.serialize(key)), this.serialize(child)));
            return result;
        }
        return this.serializeFields(value);
    }

    public Map<String, Object> serializeFields(Object value) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (Field field : fields(value.getClass())) {
            map.put(this.key(field), this.serialize(get(field, value)));
        }
        return map;
    }

    @SuppressWarnings("unchecked")
    public <T> @Nullable T convert(@Nullable Object data, Class<T> type) {
        return (T) this.convert(data, (Type) type);
    }

    /**
     * @param type the target, with generics, e.g. a field's {@link Field#getGenericType()}
     */
    public @Nullable Object convert(@Nullable Object data, Type type) {
        if (data == null) {
            return null;
        }

        Class<?> target = rawClass(type);
        if (target == Object.class) {
            return data;
        }

        Serializer<?> serializer = this.serializerFor(target, data);
        if (serializer != null) {
            return serializer.deserialize(new DeserializationData(data, this));
        }
        if (target == String.class) {
            return data.toString();
        }
        if (target.isPrimitive() || Number.class.isAssignableFrom(target) || target == Boolean.class || target == Character.class) {
            return primitive(data, MethodType.methodType(target).wrap().returnType());
        }
        if (target.isEnum()) {
            return enumConstant(target, data.toString());
        }
        if (target == UUID.class) {
            return UUID.fromString(data.toString());
        }
        if (target.isInstance(data) && !(data instanceof Collection) && !(data instanceof Map)) {
            return data;
        }
        if (ConfigurationSerializable.class.isAssignableFrom(target)) {
            return revive(data);
        }
        if (target.isArray()) {
            Collection<?> list = (Collection<?>) data;
            Object array = Array.newInstance(target.getComponentType(), list.size());
            int i = 0;
            for (Object element : list) {
                Array.set(array, i++, this.convert(element, target.getComponentType()));
            }
            return array;
        }
        if (Collection.class.isAssignableFrom(target)) {
            Type element = typeArgument(type, 0);
            Collection<Object> result = Set.class.isAssignableFrom(target) ? new LinkedHashSet<>() : new ArrayList<>();
            for (Object child : (Collection<?>) data) {
                result.add(this.convert(child, element));
            }
            return result;
        }
        if (Map.class.isAssignableFrom(target)) {
            Type keyType = typeArgument(type, 0);
            Type valueType = typeArgument(type, 1);
            Map<Object, Object> result = new LinkedHashMap<>();
            ((Map<?, ?>) data).forEach((key, value) -> result.put(this.convert(key, keyType), this.convert(value, valueType)));
            return result;
        }
        if (!(data instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException("Cannot convert " + data.getClass().getSimpleName() + " '" + data + "' to " + target.getName());
        }

        Object instance = instantiate(target);
        this.populate(instance, map);
        return instance;
    }

    /**
     * Sets the fields of {@code target} found in {@code data}; the rest keep their values.
     */
    public void populate(Object target, Map<?, ?> data) {
        for (Field field : fields(target.getClass())) {
            String key = this.key(field);
            if (!data.containsKey(key)) {
                continue;
            }

            Object value;
            try {
                value = this.convert(data.get(key), field.getGenericType());
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid value for '" + key + "' in " + target.getClass().getSimpleName() + ": " + e.getMessage(), e);
            }

            if (value != null || !field.getType().isPrimitive()) {
                try {
                    field.set(target, value);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
    }

    /**
     * @return whether {@link #serialize} maps this value field by field
     */
    public boolean isObject(Object value) {
        return !(value instanceof String || value instanceof Number || value instanceof Boolean || value instanceof Character
            || value instanceof UUID || value instanceof Enum || value instanceof ConfigurationSerializable
            || value instanceof Collection || value instanceof Map || value.getClass().isArray()
            || this.serializerFor(value.getClass()) != null);
    }

    /**
     * @return whether a registered {@link Serializer} handles values of this type. {@link #serialize} never uses one
     * for a String, Number or Boolean.
     */
    public boolean hasSerializer(Class<?> type) {
        return this.serializerFor(type) != null;
    }

    private @Nullable Serializer<?> serializerFor(Class<?> valueType) {
        for (Serializer<?> serializer : this.serializers) {
            if (serializer.type().isAssignableFrom(valueType)) {
                return serializer;
            }
        }
        return null;
    }

    private @Nullable Serializer<?> serializerFor(Class<?> target, Object data) {
        if (target.isInstance(data) && !(data instanceof Map) && !(data instanceof Collection) && !(data instanceof String)) {
            return null;
        }
        for (Serializer<?> serializer : this.serializers) {
            if (target.isAssignableFrom(serializer.type())) {
                return serializer;
            }
        }
        return null;
    }

    public static List<Field> fields(Class<?> type) {
        return FIELDS.get(type);
    }

    static Object get(Field field, Object target) {
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static <T> T instantiate(Class<T> type) {
        try {
            Constructor<T> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(type.getName() + " needs a no-arg constructor", e);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to create " + type.getName(), e);
        }
    }

    private static Object primitive(Object data, Class<?> type) {
        if (type == Boolean.class) {
            return data instanceof Boolean bool ? bool : Boolean.parseBoolean(data.toString());
        }
        if (type == Character.class) {
            return data.toString().charAt(0);
        }

        Number number = data instanceof Number value ? value : new BigDecimal(data.toString().trim());
        if (type == Integer.class) return number.intValue();
        if (type == Long.class) return number.longValue();
        if (type == Double.class) return number.doubleValue();
        if (type == Float.class) return number.floatValue();
        if (type == Short.class) return number.shortValue();
        if (type == Byte.class) return number.byteValue();
        return number;
    }

    @SuppressWarnings("rawtypes")
    private static Object enumConstant(Class<?> type, String name) {
        for (Object constant : type.getEnumConstants()) {
            if (((Enum) constant).name().equalsIgnoreCase(name)) {
                return constant;
            }
        }
        throw new IllegalArgumentException("Unknown " + type.getSimpleName() + " '" + name + "'");
    }

    private static Object revive(Object data) {
        if (data instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, value) -> result.put(String.valueOf(key), revive(value)));
            return result.containsKey(ConfigurationSerialization.SERIALIZED_TYPE_KEY)
                ? ConfigurationSerialization.deserializeObject(result)
                : result;
        }
        if (data instanceof List<?> list) {
            List<Object> result = new ArrayList<>(list.size());
            list.forEach(element -> result.add(revive(element)));
            return result;
        }
        return data;
    }

    private static Class<?> rawClass(Type type) {
        if (type instanceof Class<?> type1) return type1;
        if (type instanceof ParameterizedType parameterized) return rawClass(parameterized.getRawType());
        if (type instanceof GenericArrayType array)
            return Array.newInstance(rawClass(array.getGenericComponentType()), 0).getClass();
        if (type instanceof WildcardType wildcard) return rawClass(wildcard.getUpperBounds()[0]);
        return Object.class;
    }

    private static Type typeArgument(Type type, int index) {
        return type instanceof ParameterizedType parameterized ? parameterized.getActualTypeArguments()[index] : Object.class;
    }
}
