package org.hanayori.aster.config.serializer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.meta.PotionMeta;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;

/**
 * Lets {@link PotionMeta} fields load; the keys are {@link ItemMetaSerializer}'s.
 */
@Service
public class PotionMetaSerializer implements Serializer<PotionMeta> {

    private final ItemMetaSerializer meta = new ItemMetaSerializer();

    @Override
    public Class<PotionMeta> type() {
        return PotionMeta.class;
    }

    @Override
    public void serialize(PotionMeta value, SerializationData data) {
        this.meta.serialize(value, data);
    }

    @Override
    public PotionMeta deserialize(DeserializationData data) {
        return (PotionMeta) this.meta.apply(Bukkit.getItemFactory().getItemMeta(Material.POTION), data);
    }
}
