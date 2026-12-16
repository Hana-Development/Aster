package org.hanayori.aster.hologram;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HologramTest {

    // ponytail: constants only; spawning needs a running server + PacketEvents (MockBukkit if wanted)
    @Test
    void constants() {
        assertEquals(0, Hologram.TRANSPARENT.getAlpha());
        assertEquals(1000, Hologram.LINE_WIDTH);
    }
}
