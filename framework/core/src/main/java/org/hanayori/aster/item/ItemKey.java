package org.hanayori.aster.item;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

public record ItemKey<T>(NamespacedKey key, PersistentDataType<?, T> type) {

    public static ItemKey<String> ofString(String id) {
        return new ItemKey<>(new NamespacedKey("aster", id), PersistentDataType.STRING);
    }

    public static ItemKey<Integer> ofInt(String id) {
        return new ItemKey<>(new NamespacedKey("aster", id), PersistentDataType.INTEGER);
    }

    public static ItemKey<Double> ofDouble(String id) {
        return new ItemKey<>(new NamespacedKey("aster", id), PersistentDataType.DOUBLE);
    }

    public static ItemKey<Byte> ofBoolean(String id) {
        return new ItemKey<>(new NamespacedKey("aster", id), PersistentDataType.BYTE);
    }

    public static <P, C> ItemKey<C> of(NamespacedKey key, PersistentDataType<P, C> type) {
        return new ItemKey<>(key, type);
    }

    public T get(@NotNull ItemStack item) {
        if (!item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(this.key, this.type);
    }

    public boolean has(@NotNull ItemStack item) {
        if (!item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(this.key, this.type);
    }
}
