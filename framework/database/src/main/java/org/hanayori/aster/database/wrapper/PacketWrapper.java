package org.hanayori.aster.database.wrapper;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import lombok.experimental.UtilityClass;
import org.hanayori.aster.database.packet.RedisPacket;

@UtilityClass
public class PacketWrapper {

    public byte[] writePacket(RedisPacket packet) {
        ByteArrayDataOutput output = ByteStreams.newDataOutput();
        output.writeUTF(packet.getPacketId());
        packet.write(output);

        return output.toByteArray();
    }

    public String readPacketId(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }

        ByteArrayDataInput input = ByteStreams.newDataInput(bytes);
        return input.readUTF();
    }

    public void readPacketData(byte[] bytes, RedisPacket target) {
        ByteArrayDataInput input = ByteStreams.newDataInput(bytes);
        input.readUTF();
        target.read(input);
    }
}
