package org.hanayori.aster.database.packet;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import lombok.Getter;
import lombok.Setter;

public abstract class RedisPacket {

    @Setter
    @Getter
    private Runnable onComplete;

    public abstract String getPacketId();

    public abstract void read(ByteArrayDataInput input);

    public abstract void write(ByteArrayDataOutput output);

    public abstract void execute();

    public RedisPacket whenComplete(Runnable callback) {
        this.onComplete = callback;
        return this;
    }
}
