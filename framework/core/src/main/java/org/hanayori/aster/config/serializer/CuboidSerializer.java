package org.hanayori.aster.config.serializer;

import org.hanayori.aster.component.Service;
import org.hanayori.aster.config.DeserializationData;
import org.hanayori.aster.config.SerializationData;
import org.hanayori.aster.config.Serializer;
import org.hanayori.aster.util.cuboid.Cuboid;

@Service
public class CuboidSerializer implements Serializer<Cuboid> {

    @Override
    public Class<Cuboid> type() {
        return Cuboid.class;
    }

    @Override
    public void serialize(Cuboid cuboid, SerializationData data) {
        data.add("world", cuboid.getWorldName());
        data.add("x1", cuboid.getX1());
        data.add("y1", cuboid.getY1());
        data.add("z1", cuboid.getZ1());
        data.add("x2", cuboid.getX2());
        data.add("y2", cuboid.getY2());
        data.add("z2", cuboid.getZ2());
    }

    @Override
    public Cuboid deserialize(DeserializationData data) {
        return new Cuboid(
            data.get("world", String.class),
            data.get("x1", int.class),
            data.get("y1", int.class),
            data.get("z1", int.class),
            data.get("x2", int.class),
            data.get("y2", int.class),
            data.get("z2", int.class)
        );
    }
}
