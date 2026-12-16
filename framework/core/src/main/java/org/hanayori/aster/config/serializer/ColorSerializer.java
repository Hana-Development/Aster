package org.hanayori.aster.config.serializer;

import org.bukkit.Color;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;

/**
 * Writes a color as {@code #RRGGBB}, dropping alpha.
 */
@Service
public class ColorSerializer implements Serializer<Color> {

    @Override
    public Class<Color> type() {
        return Color.class;
    }

    @Override
    public void serialize(Color color, SerializationData data) {
        data.setValue(String.format("#%06X", color.asRGB()));
    }

    @Override
    public Color deserialize(DeserializationData data) {
        String value = data.getValue(String.class);
        try {
            return Color.fromRGB(Integer.parseInt(value.startsWith("#") ? value.substring(1) : value, 16));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid color '" + value + "', expected #RRGGBB", e);
        }
    }
}
