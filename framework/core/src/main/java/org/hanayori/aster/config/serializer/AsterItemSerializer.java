package org.hanayori.aster.config.serializer;

import org.bukkit.inventory.ItemStack;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;
import org.hanayori.aster.item.AsterItem;

@Service
public class AsterItemSerializer implements Serializer<AsterItem> {

    private final ItemStackSerializer items = new ItemStackSerializer();

    @Override
    public Class<AsterItem> type() {
        return AsterItem.class;
    }

    @Override
    public void serialize(AsterItem asterItem, SerializationData data) {
        data.add("id", asterItem.getName());
        this.items.serialize(asterItem.getItem(), data);

        String execute = asterItem.getExecute();
        if (execute != null && !execute.isBlank()) {
            data.add("execute", execute);
        }
    }

    @Override
    public AsterItem deserialize(DeserializationData data) {
        String id = data.get("id", String.class);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Missing 'id' for item");
        }

        ItemStack item;
        try {
            item = this.items.deserialize(data);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(e.getMessage() + " for item '" + id + "'", e);
        }

        String execute = data.get("execute", String.class);
        if (execute == null || execute.isBlank()) {
            return AsterItem.of(id, item);
        }

        return AsterItem.of(id, item, execute);
    }
}
