package org.hanayori.aster.timer;

import org.bukkit.event.server.PluginDisableEvent;
import org.hanayori.aster.test.AsterTest;
import org.hanayori.aster.timer.impl.PlayerTimer;
import org.hanayori.aster.timer.impl.ServerTimer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TimerServiceTest extends AsterTest {

    private TimerService service;

    @BeforeEach
    void setUp() {
        this.service = new TimerService(this.plugin);
    }

    @Test
    void serverTimerRunsToEndAndIsRemoved() {
        AtomicInteger ticks = new AtomicInteger(), ends = new AtomicInteger();
        ServerTimer timer = this.service.createServerTimer("round", 3, TimeUnit.SECONDS);
        timer.onTick(t -> ticks.incrementAndGet()).onEnd(t -> ends.incrementAndGet()).start(false);
        assertSame(timer, this.service.getServerTimer("round"));

        tick(40);
        assertEquals(1, timer.getTimeRemaining(TimeUnit.SECONDS));
        assertTrue(timer.isRunning());

        tick(20);
        assertEquals(2, ticks.get());
        assertEquals(1, ends.get());
        assertFalse(timer.isRunning());
        assertNull(this.service.getServerTimer("round"));
    }

    @Test
    void recreatingCancelsTheRunningTimer() {
        AtomicInteger cancels = new AtomicInteger();
        ServerTimer first = this.service.createServerTimer("id", 10_000);
        first.onCancel(t -> cancels.incrementAndGet()).start(false);

        ServerTimer second = this.service.createServerTimer("id", 10_000);
        assertEquals(1, cancels.get());
        assertFalse(first.isRunning());
        assertSame(second, this.service.getServerTimer("id"));
    }

    @Test
    void playerTimerRunsOnThePlayer() {
        PlayerMock player = this.server.addPlayer();
        AtomicInteger ends = new AtomicInteger();
        PlayerTimer timer = this.service.createPlayerTimer("cooldown", player, 1, TimeUnit.SECONDS);
        timer.onEnd(t -> ends.incrementAndGet()).start(false);
        assertSame(player, timer.getPlayer());
        assertSame(timer, this.service.getPlayerTimer("cooldown", player));

        tick(20);
        assertEquals(1, ends.get());
        assertNull(this.service.getPlayerTimer("cooldown", player));
    }

    @Test
    void pausedTimerDoesNotCountDown() {
        ServerTimer timer = this.service.createServerTimer("p", 5, TimeUnit.SECONDS);
        timer.start(false);
        timer.pause();
        tick(40);
        assertEquals(5, timer.getTimeRemaining(TimeUnit.SECONDS));
        timer.resume();
        tick(20);
        assertEquals(4, timer.getTimeRemaining(TimeUnit.SECONDS));
    }

    // an inline mock keeps the real class, so it shares the classloader of the callbacks written in this test
    public static class OwnerPlugin extends org.bukkit.plugin.java.JavaPlugin {
    }

    @Test
    void disablingAPluginCancelsOnlyItsTimers() {
        OwnerPlugin owner = org.mockito.Mockito.mock(OwnerPlugin.class);
        ServerTimer owned = this.service.createServerTimer("owned", 10_000);
        owned.onEnd(t -> {}).start(false);
        ServerTimer other = this.service.createServerTimer("other", 10_000);
        other.start(false);

        this.service.onPluginDisable(new PluginDisableEvent(owner));
        assertFalse(owned.isRunning());
        assertNull(this.service.getServerTimer("owned"));
        assertTrue(other.isRunning());
    }

    @Test
    void shutdownCancelsEverything() {
        PlayerMock player = this.server.addPlayer();
        ServerTimer server = this.service.createServerTimer("s", 10_000);
        PlayerTimer personal = this.service.createPlayerTimer("p", player, 10_000);
        server.start(false);
        personal.start(false);

        this.service.onPostDestroy();
        assertFalse(server.isRunning());
        assertFalse(personal.isRunning());
    }
}
