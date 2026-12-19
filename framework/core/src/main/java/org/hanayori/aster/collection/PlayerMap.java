package org.hanayori.aster.collection;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Function;

public class PlayerMap<T> {

    private final Map<UUID, T> players = new ConcurrentHashMap<>();

    public int count() {
        return this.players.size();
    }

    public boolean isEmpty() {
        return this.players.isEmpty();
    }

    public @Nullable T get(Player player) {
        return this.players.get(player.getUniqueId());
    }

    public T getOrDefault(Player player, T defaultValue) {
        return this.players.getOrDefault(player.getUniqueId(), defaultValue);
    }

    public T put(Player player, T value) {
        return this.players.put(player.getUniqueId(), value);
    }

    public T putIfAbsent(Player player, T value) {
        return this.players.putIfAbsent(player.getUniqueId(), value);
    }

    public T computeIfAbsent(Player player, Function<Player, T> mappingFunction) {
        return this.players.computeIfAbsent(player.getUniqueId(), uuid -> mappingFunction.apply(player));
    }

    public T remove(Player player) {
        return this.players.remove(player.getUniqueId());
    }

    public boolean replace(Player player, T oldValue, T newValue) {
        return this.players.replace(player.getUniqueId(), oldValue, newValue);
    }

    public boolean contains(Player player) {
        return this.players.containsKey(player.getUniqueId());
    }

    public boolean containsValue(T value) {
        return this.players.containsValue(value);
    }

    public void clear() {
        this.players.clear();
    }

    public @Nullable Player random() {
        if (this.players.isEmpty()) {
            return null;
        }

        int targetIndex = ThreadLocalRandom.current().nextInt(this.players.size());
        int i = 0;
        for (UUID uuid : this.players.keySet()) {
            if (i == targetIndex) {
                return Bukkit.getServer().getPlayer(uuid);
            }
            i++;
        }
        return null;
    }

    public void forEach(BiConsumer<Player, T> consumer) {
        for (Map.Entry<UUID, T> entry : this.players.entrySet()) {
            Player player = Bukkit.getServer().getPlayer(entry.getKey());
            if (player != null) {
                consumer.accept(player, entry.getValue());
            }
        }
    }

    public void removeIf(BiPredicate<Player, T> predicate) {
        Iterator<Map.Entry<UUID, T>> iterator = this.players.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, T> entry = iterator.next();
            Player player = Bukkit.getServer().getPlayer(entry.getKey());
            if (player != null && predicate.test(player, entry.getValue())) {
                iterator.remove();
            }
        }
    }

    public Set<Map.Entry<Player, T>> entrySet() {
        Set<Map.Entry<Player, T>> set = new HashSet<>();
        for (Map.Entry<UUID, T> entry : this.players.entrySet()) {
            Player player = Bukkit.getServer().getPlayer(entry.getKey());
            if (player != null) {
                set.add(Map.entry(player, entry.getValue()));
            }
        }
        return set;
    }

    public Set<Player> keySet() {
        Set<Player> onlinePlayers = new HashSet<>();
        for (UUID uuid : this.players.keySet()) {
            Player player = Bukkit.getServer().getPlayer(uuid);
            if (player != null) {
                onlinePlayers.add(player);
            }
        }
        return onlinePlayers;
    }

    public Collection<T> values() {
        return this.players.values();
    }

    public Map<Player, T> filter(BiPredicate<Player, T> predicate) {
        Map<Player, T> result = new HashMap<>();
        forEach((player, value) -> {
            if (predicate.test(player, value)) {
                result.put(player, value);
            }
        });
        return result;
    }

    public void purgeOffline() {
        this.players.keySet().removeIf(uuid -> Bukkit.getServer().getPlayer(uuid) == null);
    }
}
