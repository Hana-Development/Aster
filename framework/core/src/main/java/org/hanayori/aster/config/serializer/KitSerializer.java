package org.hanayori.aster.config.serializer;

import org.bukkit.inventory.ItemStack;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;
import org.hanayori.aster.kit.Kit;

import java.util.Base64;

@Service
public class KitSerializer implements Serializer<Kit> {

    @Override
    public Class<Kit> type() {
        return Kit.class;
    }

    @Override
    public void serialize(Kit kit, SerializationData data) {
        data.add("name", kit.getName());
        data.add("armors", this.encode(kit.getArmors()));
        data.add("items", this.encode(kit.getItems()));
    }

    @Override
    public Kit deserialize(DeserializationData data) {
        return Kit.of(
            data.get("name", String.class),
            this.decode(data.get("armors", String.class)),
            this.decode(data.get("items", String.class))
        );
    }

    private String encode(ItemStack[] array) {
        return Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(array));
    }

    private ItemStack[] decode(String data) {
        return ItemStack.deserializeItemsFromBytes(Base64.getMimeDecoder().decode(data));
    }
}
