package org.hanayori.aster.config.serializer;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.NamespacedKey;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;

@Service
public class PotionEffectSerializer implements Serializer<PotionEffect> {

    @Override
    public Class<PotionEffect> type() {
        return PotionEffect.class;
    }

    @Override
    public void serialize(PotionEffect effect, SerializationData data) {
        data.add("type", effect.getType().getKey().toString());
        data.add("duration", effect.getDuration());

        if (effect.getAmplifier() != 0) {
            data.add("amplifier", effect.getAmplifier());
        }

        if (effect.isAmbient()) {
            data.add("ambient", true);
        }

        if (!effect.hasParticles()) {
            data.add("particles", false);
        }

        if (!effect.hasIcon()) {
            data.add("icon", false);
        }
    }

    /**
     * A missing {@code duration} means infinite.
     */
    @Override
    public PotionEffect deserialize(DeserializationData data) {
        String typeName = data.get("type", String.class);
        NamespacedKey key = typeName == null ? null : NamespacedKey.fromString(typeName.toLowerCase());
        PotionEffectType type = key == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.MOB_EFFECT).get(key);
        if (type == null) {
            throw new IllegalArgumentException("Unknown potion effect '" + typeName + "'");
        }

        return new PotionEffect(
            type,
            data.has("duration") ? data.get("duration", int.class) : PotionEffect.INFINITE_DURATION,
            data.has("amplifier") ? data.get("amplifier", int.class) : 0,
            data.has("ambient") && data.get("ambient", boolean.class),
            !data.has("particles") || data.get("particles", boolean.class),
            !data.has("icon") || data.get("icon", boolean.class)
        );
    }
}
