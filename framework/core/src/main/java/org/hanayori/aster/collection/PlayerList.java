package org.hanayori.aster.collection;

import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

@RequiredArgsConstructor
public class PlayerList {

    private final Set<UUID> players = ConcurrentHashMap.newKeySet();

    public int count() {
        return this.players.size();
    }

    public boolean isEmpty() {
        return this.players.isEmpty();
    }

    public boolean add(Player player) {
        return this.players.add(player.getUniqueId());
    }

    public boolean addAll(Collection<Player> playersToAdd) {
        boolean modified = false;
        for (Player player : playersToAdd) {
            if (this.players.add(player.getUniqueId())) {
                modified = true;
            }
        }
        return modified;
    }

    public boolean remove(Player player) {
        return this.players.remove(player.getUniqueId());
    }

    public boolean contains(Player player) {
        return this.players.contains(player.getUniqueId());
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
        for (UUID uuid : this.players) {
            if (i == targetIndex) {
                return Bukkit.getServer().getPlayer(uuid);
            }
            i++;
        }
        return null;
    }

    public void forEach(Consumer<Player> consumer) {
        for (UUID uuid : this.players) {
            Player player = Bukkit.getServer().getPlayer(uuid);
            if (player != null) {
                consumer.accept(player);
            }
        }
    }

    public boolean anyMatch(Predicate<Player> predicate) {
        for (UUID uuid : this.players) {
            Player player = Bukkit.getServer().getPlayer(uuid);
            if (player != null && predicate.test(player)) {
                return true;
            }
        }
        return false;
    }

    public List<Player> toList() {
        List<Player> list = new ArrayList<>();
        for (UUID uuid : this.players) {
            Player player = Bukkit.getServer().getPlayer(uuid);
            if (player != null) {
                list.add(player);
            }
        }
        return list;
    }

    public Set<Player> filter(Predicate<Player> predicate) {
        Set<Player> filtered = new HashSet<>();
        for (UUID uuid : this.players) {
            Player player = Bukkit.getServer().getPlayer(uuid);
            if (player != null && predicate.test(player)) {
                filtered.add(player);
            }
        }
        return filtered;
    }

    public Stream<Player> stream() {
        return this.players.stream()
            .map(Bukkit.getServer()::getPlayer)
            .filter(Objects::nonNull);
    }

    public void purgeOffline() {
        this.players.removeIf(uuid -> Bukkit.getServer().getPlayer(uuid) == null);
    }
}
