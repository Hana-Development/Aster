package org.hanayori.aster.item;

import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

@Getter
public class AsterItem {

    public static final ItemKey<String> ASTER_ITEM_KEY = ItemKey.ofString("aster_executed_item");

    private final String name;
    private final ItemStack item;
    private final String execute;
    private final Consumer<PlayerInteractEvent> event;

    private AsterItem(
        @NotNull String name,
        @NotNull ItemStack item,
        @Nullable String execute,
        @Nullable Consumer<PlayerInteractEvent> event
    ) {
        this.name = name;
        this.item = ItemBuilder.of(item).tag(ASTER_ITEM_KEY, name).build();
        this.execute = execute;
        this.event = event;
    }

    public static AsterItem of(@NotNull String name, @NotNull ItemStack item) {
        return new AsterItem(name, item, null, null);
    }

    public static AsterItem of(@NotNull String name, @NotNull ItemStack item, @NotNull Consumer<PlayerInteractEvent> event) {
        return new AsterItem(name, item, null, event);
    }

    public static AsterItem of(@NotNull String name, @NotNull ItemStack item, @NotNull String execute) {
        return new AsterItem(name, item, execute, null);
    }

    public static AsterItem of(
        @NotNull String name,
        @NotNull ItemStack item,
        @Nullable Consumer<PlayerInteractEvent> event,
        @Nullable String execute
    ) {
        return new AsterItem(name, item, execute, event);
    }

    public @NotNull ItemStack getItem() {
        return this.item.clone();
    }

    public void set(@NotNull Player player, int slot) {
        player.getInventory().setItem(slot, getItem());
    }

    public record Action(@NotNull String id, @NotNull Consumer<Player> consumer) {
    }
}
