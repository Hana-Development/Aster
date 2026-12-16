package org.hanayori.aster.config.serializer;

import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;
import org.hanayori.aster.util.position.Position;

@Service
public class PositionSerializer implements Serializer<Position> {

    @Override
    public Class<Position> type() {
        return Position.class;
    }

    @Override
    public void serialize(Position value, SerializationData data) {
        data.setValue(value.toString());
    }

    @Override
    public Position deserialize(DeserializationData data) {
        return Position.fromString(data.getValue(String.class));
    }
}
