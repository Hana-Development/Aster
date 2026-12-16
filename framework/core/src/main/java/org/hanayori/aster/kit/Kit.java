package org.hanayori.aster.kit;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.lang3.RandomStringUtils;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

@Getter
@Setter
@AllArgsConstructor
public class Kit {

    private String name;
    private ItemStack[] armors;
    private ItemStack[] items;

    public Kit(@NotNull String name) {
        this(name, new ItemStack[0], new ItemStack[0]);
    }

    public static Kit empty() {
        return new Kit(RandomStringUtils.randomAlphanumeric(8));
    }

    public static Kit of(@NotNull String name) {
        return new Kit(name);
    }

    public static Kit of(ItemStack[] armors, ItemStack[] items) {
        return new Kit(RandomStringUtils.randomAlphanumeric(8), armors, items);
    }

    public static Kit of(String name, ItemStack[] armors, ItemStack[] items) {
        return new Kit(name, armors, items);
    }

    public static Kit of(Player player) {
        PlayerInventory inv = player.getInventory();
        return new Kit(
            RandomStringUtils.randomAlphanumeric(8),
            cloneItemArray(inv.getArmorContents()),
            cloneItemArray(inv.getStorageContents())
        );
    }

    public static Kit of(String name, Player player) {
        PlayerInventory inv = player.getInventory();
        return new Kit(
            name,
            cloneItemArray(inv.getArmorContents()),
            cloneItemArray(inv.getStorageContents())
        );
    }

    public void applyTo(Player player) {
        PlayerInventory inv = player.getInventory();
        inv.setArmorContents(cloneItemArray(this.armors));
        inv.setStorageContents(cloneItemArray(this.items));
    }

    private static ItemStack[] cloneItemArray(ItemStack[] source) {
        if (source == null) {
            return new ItemStack[0];
        }

        return Arrays.stream(source)
            .map(item -> item == null ? null : item.clone())
            .toArray(ItemStack[]::new);
    }
}
