package org.hanayori.aster.schedule;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class SchedulerTest {

    private final Scheduler scheduler = Mockito.mock(Scheduler.class, Mockito.CALLS_REAL_METHODS);
    private final AtomicInteger runs = new AtomicInteger();

    @Test
    void executeRunsImmediatelyOnOwnThread() {
        Mockito.doReturn(true).when(scheduler).isCurrentThread();

        assertTrue(scheduler.execute(runs::incrementAndGet).isDone());
        assertEquals(1, runs.get());
        verify(scheduler, never()).schedule(any());
    }

    @Test
    void executeSchedulesFromAnotherThread() {
        CompletableFuture<Object> scheduled = new CompletableFuture<>();
        Mockito.doReturn(false).when(scheduler).isCurrentThread();
        Mockito.doReturn(scheduled).when(scheduler).schedule(Mockito.<Callable<Object>>any());

        assertSame(scheduled, scheduler.execute(runs::incrementAndGet));
        assertEquals(0, runs.get());
    }
}
