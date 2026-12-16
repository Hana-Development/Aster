package org.hanayori.aster.config.serializer;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;

@Service
public class ItemStackSerializer implements Serializer<ItemStack> {

    private final ItemMetaSerializer meta = new ItemMetaSerializer();

    @Override
    public Class<ItemStack> type() {
        return ItemStack.class;
    }

    @Override
    public void serialize(ItemStack item, SerializationData data) {
        data.add("material", item.getType().name());

        if (item.getAmount() != 1) {
            data.add("amount", item.getAmount());
        }

        if (item.hasItemMeta()) {
            this.meta.serialize(item.getItemMeta(), data);
        }
    }

    @Override
    public ItemStack deserialize(DeserializationData data) {
        String materialName = data.get("material", String.class);
        Material material = Material.matchMaterial(materialName);
        if (material == null) {
            throw new IllegalArgumentException("Unknown material '" + materialName + "'");
        }

        ItemStack item = new ItemStack(material, data.has("amount") ? data.get("amount", int.class) : 1);
        if (item.getItemMeta() != null) {
            item.setItemMeta(this.meta.apply(item.getItemMeta(), data));
        }
        return item;
    }
}
