package org.hanayori.aster.config.serializer;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.meta.components.CustomModelDataComponent;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.inventory.meta.components.FoodComponent;
import org.bukkit.inventory.meta.components.UseCooldownComponent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;
import org.hanayori.aster.util.text.TextUtil;
import org.jetbrains.annotations.Nullable;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ItemMetaSerializer implements Serializer<ItemMeta> {

    @Override
    public Class<ItemMeta> type() {
        return ItemMeta.class;
    }

    @Override
    public void serialize(ItemMeta meta, SerializationData data) {
        if (meta.hasCustomName()) {
            data.add("name", this.unwrap(meta.customName()));
        }

        if (meta.hasItemName()) {
            data.add("item-name", TextUtil.toMiniMessage(meta.itemName()));
        }

        List<Component> lore = meta.lore();
        if (lore != null && !lore.isEmpty()) {
            data.add("lore", lore.stream().map(this::unwrap).toList());
        }

        if (meta.hasEnchants()) {
            Map<String, Integer> enchants = new LinkedHashMap<>();
            meta.getEnchants().forEach((enchant, level) -> enchants.put(enchant.getKey().toString(), level));
            data.add("enchants", enchants);
        }

        if (!meta.getItemFlags().isEmpty()) {
            data.add("flags", meta.getItemFlags().stream().map(ItemFlag::name).toList());
        }

        if (meta.isUnbreakable()) {
            data.add("unbreakable", true);
        }

        if (meta.hasItemModel()) {
            data.add("item-model", meta.getItemModel().toString());
        }

        if (meta.hasTooltipStyle()) {
            data.add("tooltip-style", meta.getTooltipStyle().toString());
        }

        if (meta.isHideTooltip()) {
            data.add("hide-tooltip", true);
        }

        if (meta.hasEnchantmentGlintOverride()) {
            data.add("enchantment-glint", meta.getEnchantmentGlintOverride());
        }

        if (meta.isGlider()) {
            data.add("glider", true);
        }

        if (meta.isFireResistant()) {
            data.add("fire-resistant", true);
        }

        if (meta.hasMaxStackSize()) {
            data.add("max-stack-size", meta.getMaxStackSize());
        }

        if (meta.hasRarity()) {
            data.add("rarity", meta.getRarity().name());
        }

        if (meta.hasEnchantable()) {
            data.add("enchantable", meta.getEnchantable());
        }

        if (meta instanceof Damageable damageable) {
            if (damageable.hasDamage()) {
                data.add("damage", damageable.getDamage());
            }
            if (damageable.hasMaxDamage()) {
                data.add("max-damage", damageable.getMaxDamage());
            }
        }

        if (meta instanceof Repairable repairable && repairable.hasRepairCost()) {
            data.add("repair-cost", repairable.getRepairCost());
        }

        if (meta.hasAttributeModifiers()) {
            List<Map<String, Object>> attributes = new ArrayList<>();
            meta.getAttributeModifiers().forEach((attribute, modifier) -> {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("attribute", attribute.getKey().toString());
                map.put("key", modifier.getKey().toString());
                map.put("amount", modifier.getAmount());
                map.put("operation", modifier.getOperation().name());
                map.put("slot", modifier.getSlotGroup().toString());
                attributes.add(map);
            });
            data.add("attributes", attributes);
        }

        if (meta.hasFood()) {
            FoodComponent food = meta.getFood();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("nutrition", food.getNutrition());
            map.put("saturation", food.getSaturation());
            map.put("can-always-eat", food.canAlwaysEat());
            data.add("food", map);
        }

        if (meta.hasUseCooldown()) {
            UseCooldownComponent cooldown = meta.getUseCooldown();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("seconds", cooldown.getCooldownSeconds());
            if (cooldown.getCooldownGroup() != null) {
                map.put("group", cooldown.getCooldownGroup().toString());
            }
            data.add("use-cooldown", map);
        }

        if (meta.hasEquippable()) {
            EquippableComponent equippable = meta.getEquippable();
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("slot", equippable.getSlot().name());
            if (equippable.getModel() != null) {
                map.put("model", equippable.getModel().toString());
            }
            if (equippable.getCameraOverlay() != null) {
                map.put("camera-overlay", equippable.getCameraOverlay().toString());
            }
            map.put("dispensable", equippable.isDispensable());
            map.put("swappable", equippable.isSwappable());
            map.put("damage-on-hurt", equippable.isDamageOnHurt());
            map.put("equip-on-interact", equippable.isEquipOnInteract());
            data.add("equippable", map);
        }

        if (meta.hasCustomModelDataComponent()) {
            CustomModelDataComponent model = meta.getCustomModelDataComponent();
            Map<String, Object> map = new LinkedHashMap<>();
            if (!model.getFloats().isEmpty()) {
                map.put("floats", model.getFloats());
            }
            if (!model.getStrings().isEmpty()) {
                map.put("strings", model.getStrings());
            }
            if (!model.getFlags().isEmpty()) {
                map.put("flags", model.getFlags());
            }
            data.add("custom-model-data", map);
        }

        if (meta instanceof PotionMeta potion) {
            if (potion.hasBasePotionType()) {
                data.add("potion-type", potion.getBasePotionType().name());
            }
            if (potion.hasCustomEffects()) {
                data.add("effects", potion.getCustomEffects());
            }
            if (potion.hasColor()) {
                data.add("color", potion.getColor());
            }
        }

        if (meta instanceof LeatherArmorMeta leather && leather.isDyed()) {
            data.add("color", leather.getColor());
        }

        if (meta instanceof SkullMeta skullMeta) {
            PlayerProfile profile = skullMeta.getPlayerProfile();
            URL skinUrl = profile == null ? null : profile.getTextures().getSkin();
            if (skinUrl != null) {
                data.add("skull-url", skinUrl.toString());
            } else if (skullMeta.getOwningPlayer() != null && skullMeta.getOwningPlayer().getName() != null) {
                data.add("skull-owner", skullMeta.getOwningPlayer().getName());
            }
        }
    }

    /**
     * Without an item to take the meta type from, skull keys give a {@link SkullMeta}, potion keys a {@link PotionMeta}
     * and anything else a plain meta.
     */
    @Override
    public ItemMeta deserialize(DeserializationData data) {
        Material material = data.has("skull-url") || data.has("skull-owner") ? Material.PLAYER_HEAD
            : data.has("potion-type") || data.has("effects") ? Material.POTION
            : Material.STONE;
        return this.apply(Bukkit.getItemFactory().getItemMeta(material), data);
    }

    /**
     * Sets the keys found in {@code data} on {@code meta}.
     */
    public ItemMeta apply(ItemMeta meta, DeserializationData data) {
        if (data.has("name")) {
            meta.customName(this.wrap(data.get("name", String.class)));
        }

        if (data.has("item-name")) {
            meta.itemName(TextUtil.colorize(data.get("item-name", String.class)));
        }

        if (data.has("lore")) {
            meta.lore(Arrays.stream(data.get("lore", String[].class)).map(this::wrap).toList());
        }

        if (data.has("enchants")) {
            data.getAsMap("enchants", String.class, Integer.class).forEach((key, level) -> {
                NamespacedKey namespacedKey = NamespacedKey.fromString(key);
                Enchantment enchantment = namespacedKey == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(namespacedKey);
                if (enchantment == null) {
                    throw new IllegalArgumentException("Unknown enchantment '" + key + "'");
                }
                meta.addEnchant(enchantment, level, true);
            });
        }

        if (data.has("flags")) {
            for (String flag : data.get("flags", String[].class)) {
                meta.addItemFlags(ItemFlag.valueOf(flag.toUpperCase()));
            }
        }

        if (data.has("unbreakable")) {
            meta.setUnbreakable(data.get("unbreakable", boolean.class));
        }

        if (data.has("item-model")) {
            meta.setItemModel(this.key(data.get("item-model", String.class)));
        }

        if (data.has("tooltip-style")) {
            meta.setTooltipStyle(this.key(data.get("tooltip-style", String.class)));
        }

        if (data.has("hide-tooltip")) {
            meta.setHideTooltip(data.get("hide-tooltip", boolean.class));
        }

        if (data.has("enchantment-glint")) {
            meta.setEnchantmentGlintOverride(data.get("enchantment-glint", Boolean.class));
        }

        if (data.has("glider")) {
            meta.setGlider(data.get("glider", boolean.class));
        }

        if (data.has("fire-resistant")) {
            meta.setFireResistant(data.get("fire-resistant", boolean.class));
        }

        if (data.has("max-stack-size")) {
            meta.setMaxStackSize(data.get("max-stack-size", Integer.class));
        }

        if (data.has("rarity")) {
            meta.setRarity(data.get("rarity", ItemRarity.class));
        }

        if (data.has("enchantable")) {
            meta.setEnchantable(data.get("enchantable", Integer.class));
        }

        if (meta instanceof Damageable damageable) {
            if (data.has("max-damage")) {
                damageable.setMaxDamage(data.get("max-damage", Integer.class));
            }
            if (data.has("damage")) {
                damageable.setDamage(data.get("damage", int.class));
            }
        }

        if (meta instanceof Repairable repairable && data.has("repair-cost")) {
            repairable.setRepairCost(data.get("repair-cost", int.class));
        }

        if (data.has("attributes")) {
            Map<?, ?>[] attributes = data.get("attributes", Map[].class);
            for (int i = 0; i < attributes.length; i++) {
                Map<?, ?> map = attributes[i];
                String attributeName = String.valueOf(map.get("attribute"));
                Attribute attribute = RegistryAccess.registryAccess().getRegistry(RegistryKey.ATTRIBUTE).get(this.key(attributeName));
                if (attribute == null) {
                    throw new IllegalArgumentException("Unknown attribute '" + attributeName + "'");
                }

                Object slotName = map.get("slot");
                EquipmentSlotGroup slot = slotName == null ? EquipmentSlotGroup.ANY : EquipmentSlotGroup.getByName(slotName.toString().toLowerCase());
                if (slot == null) {
                    throw new IllegalArgumentException("Unknown slot '" + slotName + "'");
                }

                Object keyName = map.get("key");
                NamespacedKey key = keyName == null ? new NamespacedKey("aster", attribute.getKey().getKey() + "_" + i) : this.key(keyName.toString());
                Object operation = map.get("operation");
                meta.addAttributeModifier(attribute, new AttributeModifier(
                    key,
                    map.get("amount") instanceof Number amount ? amount.doubleValue() : Double.parseDouble(String.valueOf(map.get("amount"))),
                    operation == null ? AttributeModifier.Operation.ADD_NUMBER : AttributeModifier.Operation.valueOf(operation.toString().toUpperCase()),
                    slot
                ));
            }
        }

        if (data.has("food")) {
            Map<String, Object> map = data.getAsMap("food", String.class, Object.class);
            FoodComponent food = meta.getFood();
            food.setNutrition(this.number(map, "nutrition").intValue());
            food.setSaturation(this.number(map, "saturation").floatValue());
            food.setCanAlwaysEat(Boolean.TRUE.equals(map.get("can-always-eat")));
            meta.setFood(food);
        }

        if (data.has("use-cooldown")) {
            Map<String, Object> map = data.getAsMap("use-cooldown", String.class, Object.class);
            UseCooldownComponent cooldown = meta.getUseCooldown();
            cooldown.setCooldownSeconds(this.number(map, "seconds").floatValue());
            cooldown.setCooldownGroup(this.keyOrNull(map.get("group")));
            meta.setUseCooldown(cooldown);
        }

        if (data.has("equippable")) {
            Map<String, Object> map = data.getAsMap("equippable", String.class, Object.class);
            EquippableComponent equippable = meta.getEquippable();
            equippable.setSlot(EquipmentSlot.valueOf(String.valueOf(map.get("slot")).toUpperCase()));
            equippable.setModel(this.keyOrNull(map.get("model")));
            equippable.setCameraOverlay(this.keyOrNull(map.get("camera-overlay")));
            equippable.setDispensable(!Boolean.FALSE.equals(map.get("dispensable")));
            equippable.setSwappable(!Boolean.FALSE.equals(map.get("swappable")));
            equippable.setDamageOnHurt(!Boolean.FALSE.equals(map.get("damage-on-hurt")));
            equippable.setEquipOnInteract(Boolean.TRUE.equals(map.get("equip-on-interact")));
            meta.setEquippable(equippable);
        }

        if (data.has("custom-model-data")) {
            Map<String, Object> map = data.getAsMap("custom-model-data", String.class, Object.class);
            CustomModelDataComponent model = meta.getCustomModelDataComponent();
            model.setFloats(this.list(map, "floats").stream().map(value -> Float.parseFloat(value.toString())).toList());
            model.setStrings(this.list(map, "strings").stream().map(String::valueOf).toList());
            model.setFlags(this.list(map, "flags").stream().map(value -> Boolean.parseBoolean(value.toString())).toList());
            meta.setCustomModelDataComponent(model);
        }

        if (meta instanceof PotionMeta potion) {
            if (data.has("potion-type")) {
                potion.setBasePotionType(data.get("potion-type", PotionType.class));
            }
            if (data.has("effects")) {
                for (PotionEffect effect : data.get("effects", PotionEffect[].class)) {
                    potion.addCustomEffect(effect, true);
                }
            }
            if (data.has("color")) {
                potion.setColor(data.get("color", Color.class));
            }
        }

        if (meta instanceof LeatherArmorMeta leather && data.has("color")) {
            leather.setColor(data.get("color", Color.class));
        }

        if (meta instanceof SkullMeta skullMeta) {
            if (data.has("skull-url")) {
                PlayerProfile profile = Bukkit.createProfile(UUID.randomUUID(), null);
                profile.getTextures().setSkin(this.toUrl(data.get("skull-url", String.class)));
                skullMeta.setPlayerProfile(profile);
            } else if (data.has("skull-owner")) {
                skullMeta.setOwningPlayer(Bukkit.getOfflinePlayer(data.get("skull-owner", String.class)));
            }
        }

        return meta;
    }

    private Component wrap(String text) {
        return TextUtil.colorize(text).decoration(TextDecoration.ITALIC, false);
    }

    private String unwrap(Component component) {
        return TextUtil.toMiniMessage(component.decoration(TextDecoration.ITALIC, TextDecoration.State.NOT_SET));
    }

    private NamespacedKey key(String value) {
        NamespacedKey key = NamespacedKey.fromString(value);
        if (key == null) {
            throw new IllegalArgumentException("Invalid key '" + value + "'");
        }
        return key;
    }

    private @Nullable NamespacedKey keyOrNull(@Nullable Object value) {
        return value == null ? null : this.key(value.toString());
    }

    private Number number(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? 0 : value instanceof Number number ? number : Double.parseDouble(value.toString());
    }

    private List<?> list(Map<String, Object> map, String key) {
        return map.get(key) instanceof List<?> list ? list : List.of();
    }

    private URL toUrl(String value) {
        try {
            return URI.create(value).toURL();
        } catch (IllegalArgumentException | MalformedURLException e) {
            throw new IllegalArgumentException("Invalid skull-url '" + value + "'", e);
        }
    }
}
