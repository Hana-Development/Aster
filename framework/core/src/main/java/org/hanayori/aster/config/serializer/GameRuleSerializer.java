package org.hanayori.aster.config.serializer;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.GameRule;
import org.bukkit.NamespacedKey;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;

/**
 * Writes a game rule as its key, e.g. {@code minecraft:keep_inventory}.
 */
@Service
public class GameRuleSerializer implements Serializer<GameRule<?>> {

    @Override
    @SuppressWarnings("unchecked")
    public Class<GameRule<?>> type() {
        return (Class<GameRule<?>>) (Class<?>) GameRule.class;
    }

    @Override
    public void serialize(GameRule<?> rule, SerializationData data) {
        data.setValue(rule.getKey().toString());
    }

    @Override
    public GameRule<?> deserialize(DeserializationData data) {
        String name = data.getValue(String.class);
        NamespacedKey key = NamespacedKey.fromString(name);
        GameRule<?> rule = key == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.GAME_RULE).get(key);
        if (rule == null) {
            throw new IllegalArgumentException("Unknown game rule '" + name + "'");
        }
        return rule;
    }
}
