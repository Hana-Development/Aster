package org.hanayori.aster.command;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class CooldownHandleTest {

    @Test
    void cooldownLifecycle() {
        CooldownHandle handle = new CooldownHandle(new HashMap<>(), "sender", TimeUnit.SECONDS.toMillis(10));
        assertFalse(handle.isOnCooldown());
        assertEquals(-1, handle.elapsedMillis());

        handle.cooldown();
        assertTrue(handle.isOnCooldown());
        CooldownException e = assertThrows(CooldownException.class, handle::requireNotOnCooldown);
        assertEquals("You must wait 10s before using this command again.", e.getMessage());

        handle.removeCooldown();
        assertDoesNotThrow(() -> handle.requireNotOnCooldown());
    }

    @Test
    void noDurationFails() {
        assertThrows(IllegalStateException.class, new CooldownHandle(new HashMap<>(), "k", 0)::isOnCooldown);
    }

    @Test
    void messageFormat() {
        assertTrue(new CooldownException(3_661_000).getMessage().contains("1h 1m 1s"));
        assertTrue(new CooldownException(1).getMessage().contains(" 1s "));
    }
}
