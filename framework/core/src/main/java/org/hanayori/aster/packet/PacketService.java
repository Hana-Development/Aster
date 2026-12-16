package org.hanayori.aster.packet;

import com.github.retrooper.packetevents.PacketEvents;
import org.hanayori.aster.component.Service;

/**
 * Checks the PacketEvents plugin is running; packet services {@code @DependsOn} it. The PacketEvents plugin
 * owns the API's lifecycle, so it is not loaded or terminated here.
 */
@Service
public class PacketService {

    public PacketService() {
        if (PacketEvents.getAPI() == null || !PacketEvents.getAPI().isInitialized()) {
            throw new IllegalStateException("PacketEvents is not running, install the packetevents plugin");
        }
    }
}
