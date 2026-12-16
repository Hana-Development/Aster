package org.hanayori.aster.timer;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.hanayori.aster.timer.impl.TimerBase;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TimerBaseTest {

    static class ManualTimer extends TimerBase {
        Runnable tick;
        int finished;

        ManualTimer(long seconds) {
            super(null, "t", seconds, TimeUnit.SECONDS);
        }

        @Override
        protected ScheduledTask schedule(Runnable tickTask, long ticks, boolean async) {
            this.tick = tickTask;
            return null;
        }

        @Override
        protected void onFinish() {
            this.finished++;
        }
    }

    @Test
    void countsDownAndEnds() {
        AtomicInteger ticks = new AtomicInteger(), ends = new AtomicInteger();
        ManualTimer timer = new ManualTimer(3);
        timer.onTick(t -> ticks.incrementAndGet()).onEnd(t -> ends.incrementAndGet()).start(false);

        assertEquals("00:03", timer.getFormattedTimeRemaining());
        timer.tick.run();
        timer.tick.run();
        assertEquals(1, timer.getTimeRemaining(TimeUnit.SECONDS));
        timer.tick.run();

        assertEquals(2, ticks.get());
        assertEquals(1, ends.get());
        assertEquals(1, timer.finished);
        assertFalse(timer.isRunning());
    }

    @Test
    void pauseStopsCountdown() {
        ManualTimer timer = new ManualTimer(5);
        timer.start(false);
        timer.pause();
        timer.tick.run();
        assertEquals(5000, timer.getTimeRemaining());
        timer.resume();
        timer.tick.run();
        assertEquals(4000, timer.getTimeRemaining());
    }

    @Test
    void cancelRunsCallbackOnce() {
        AtomicInteger cancels = new AtomicInteger();
        ManualTimer timer = new ManualTimer(5);
        timer.onCancel(t -> cancels.incrementAndGet()).start(false);
        timer.cancel();
        timer.cancel();
        assertEquals(1, cancels.get());
        assertEquals(1, timer.finished);
    }
}
