package org.hanayori.aster.item;

import io.papermc.paper.datacomponent.DataComponentType;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;
import org.hanayori.aster.item.impl.ItemBuilderImpl;
import org.jetbrains.annotations.Contract;

import java.net.URL;
import java.util.List;
import java.util.function.Consumer;

public interface ItemBuilder {

    static ItemBuilder of(Material material) {
        return new ItemBuilderImpl(new ItemStack(material));
    }

    static ItemBuilder of(ItemStack item) {
        return new ItemBuilderImpl(item);
    }

    static ItemBuilder ofSkull(String playerName) {
        return of(Material.PLAYER_HEAD).skullOwner(playerName);
    }

    static ItemBuilder ofSkull(URL skinTextureUrl) {
        return of(Material.PLAYER_HEAD).skullTexture(skinTextureUrl);
    }

    static ItemBuilder potion() {
        return of(Material.POTION);
    }

    @Contract("_ -> this")
    ItemBuilder splash(boolean splash);

    @Contract("_ -> this")
    ItemBuilder lingering(boolean lingering);

    @Contract("_ -> this")
    ItemBuilder addEffect(PotionEffect effect);

    @Contract("_ -> this")
    ItemBuilder potionColor(Color color);

    @Contract("_ -> this")
    ItemBuilder basePotionType(PotionType type);

    @Contract("_ -> this")
    ItemBuilder skullOwner(String playerName);

    @Contract("_ -> this")
    ItemBuilder skullTexture(URL skinTextureUrl);

    @Contract("_ -> this")
    ItemBuilder name(String name);

    @Contract("_ -> this")
    ItemBuilder amount(int amount);

    @Contract("_ -> this")
    ItemBuilder lore(List<String> lore);

    @Contract("_ -> this")
    ItemBuilder lore(String... lore);

    @Contract("_ -> this")
    ItemBuilder enchant(Enchantment enchantment);

    @Contract("_ -> this")
    ItemBuilder model(Material material);

    @Contract("_ -> this")
    ItemBuilder flags(ItemFlag... flags);

    @Contract("_ -> this")
    ItemBuilder unbreakable(boolean unbreakable);

    @Contract("_ -> this")
    ItemBuilder hideTooltip(boolean hide);

    @Contract("_ -> this")
    ItemBuilder addHiddenComponents(DataComponentType... componentTypes);

    @Contract("_, _ -> this")
    ItemBuilder enchant(Enchantment enchantment, int level);

    @Contract("_, _ -> this")
    <T> ItemBuilder tag(ItemKey<T> itemKey, T value);

    @Contract("_ -> this")
    ItemBuilder editItemMeta(Consumer<ItemMeta> consumer);

    @Contract("_, _ -> this")
    <T extends ItemMeta> ItemBuilder editItemMeta(Class<T> clazz, Consumer<T> consumer);

    @Contract(" -> new")
    ItemStack build();
}
