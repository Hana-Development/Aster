package org.hanayori.aster.item.impl;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.google.common.base.Preconditions;
import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;
import org.hanayori.aster.item.ItemBuilder;
import org.hanayori.aster.item.ItemKey;
import org.hanayori.aster.util.text.TextUtil;

import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ItemBuilderImpl implements ItemBuilder {

    private ItemStack item;

    public ItemBuilderImpl(ItemStack item) {
        this.item = item.clone();
    }

    @Override
    public ItemBuilder name(String name) {
        return this.editItemMeta(meta -> meta.customName(
            TextUtil.colorize(name).decoration(TextDecoration.ITALIC, false)
        ));
    }

    @Override
    public ItemBuilder amount(int amount) {
        this.item.setAmount(amount);
        return this;
    }

    @Override
    public ItemBuilder lore(List<String> lore) {
        return this.editItemMeta(meta -> meta.lore(lore.stream()
            .map(line -> TextUtil.colorize(line).decoration(TextDecoration.ITALIC, false))
            .collect(Collectors.toList())));
    }

    @Override
    public ItemBuilder lore(String... lore) {
        return this.lore(Arrays.asList(lore));
    }

    @Override
    public ItemBuilder enchant(Enchantment enchantment) {
        return this.enchant(enchantment, 1);
    }

    @Override
    public ItemBuilder model(Material material) {
        return this.editItemMeta(meta -> meta.setItemModel(material.getKey()));
    }

    @Override
    public ItemBuilder unbreakable(boolean unbreakable) {
        return this.editItemMeta(meta -> meta.setUnbreakable(unbreakable));
    }

    @Override
    public ItemBuilder flags(ItemFlag... flags) {
        return this.editItemMeta(meta -> {
            meta.addItemFlags(flags);
        });
    }

    @Override
    public ItemBuilder hideTooltip(boolean hide) {
        TooltipDisplay display = TooltipDisplay.tooltipDisplay()
            .hideTooltip(hide)
            .build();

        this.item.setData(DataComponentTypes.TOOLTIP_DISPLAY, display);
        return this;
    }

    @Override
    public ItemBuilder addHiddenComponents(DataComponentType... componentTypes) {
        TooltipDisplay.Builder builder = TooltipDisplay.tooltipDisplay();
        for (DataComponentType componentType : componentTypes) {
            builder.addHiddenComponents(componentType);
        }

        this.item.setData(DataComponentTypes.TOOLTIP_DISPLAY, builder.build());
        return this;
    }

    @Override
    public ItemBuilder enchant(Enchantment enchantment, int level) {
        return this.editItemMeta(meta -> meta.addEnchant(enchantment, level, true));
    }

    @Override
    public <T> ItemBuilder tag(ItemKey<T> itemKey, T value) {
        return this.editItemMeta(meta -> meta.getPersistentDataContainer().set(itemKey.key(), itemKey.type(), value));
    }

    @Override
    public ItemBuilder editItemMeta(Consumer<ItemMeta> consumer) {
        ItemMeta meta = Preconditions.checkNotNull(this.item.getItemMeta());

        try {
            consumer.accept(meta);
        } finally {
            this.item.setItemMeta(meta);
        }
        return this;
    }

    @Override
    public <T extends ItemMeta> ItemBuilder editItemMeta(Class<T> clazz, Consumer<T> consumer) {
        ItemMeta meta = Preconditions.checkNotNull(this.item.getItemMeta());
        Preconditions.checkArgument(clazz.isInstance(meta));

        try {
            consumer.accept(clazz.cast(meta));
        } finally {
            this.item.setItemMeta(meta);
        }
        return this;
    }

    @Override
    public ItemBuilder splash(boolean splash) {
        this.item = this.item.withType(splash ? Material.SPLASH_POTION : Material.POTION);
        return this;
    }

    @Override
    public ItemBuilder lingering(boolean lingering) {
        this.item = this.item.withType(lingering ? Material.LINGERING_POTION : Material.POTION);
        return this;
    }

    @Override
    public ItemBuilder potionColor(Color color) {
        return this.editItemMeta(PotionMeta.class, meta -> meta.setColor(color));
    }

    @Override
    public ItemBuilder basePotionType(PotionType type) {
        return this.editItemMeta(PotionMeta.class, meta -> meta.setBasePotionType(type));
    }

    @Override
    public ItemBuilder addEffect(PotionEffect effect) {
        return this.editItemMeta(PotionMeta.class, meta -> meta.addCustomEffect(effect, true));
    }

    @Override
    public ItemBuilder skullOwner(String playerName) {
        return this.editItemMeta(SkullMeta.class, meta -> meta.setOwningPlayer(Bukkit.getOfflinePlayer(playerName)));
    }

    @Override
    public ItemBuilder skullTexture(URL skinTextureUrl) {
        PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), null);
        profile.getTextures().setSkin(skinTextureUrl);
        return this.editItemMeta(SkullMeta.class, meta -> meta.setPlayerProfile(profile));
    }

    @Override
    public ItemStack build() {
        return this.item;
    }
}
