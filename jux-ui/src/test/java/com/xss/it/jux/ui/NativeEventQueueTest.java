package com.xss.it.jux.ui;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class NativeEventQueueTest {

    @Test
    void eventsRunInOrderOneAtATime() throws InterruptedException {
        var queue = new NativeEventQueue("test-events");
        int count = 20_000;
        List<Integer> ran = Collections.synchronizedList(new ArrayList<>());
        var running = new AtomicInteger();
        var overlaps = new AtomicInteger();
        var done = new CountDownLatch(count);
        for (int i = 0; i < count; i++) {
            int n = i;
            queue.submit(() -> {
                if (running.incrementAndGet() > 1) {
                    overlaps.incrementAndGet();
                }
                ran.add(n);
                running.decrementAndGet();
                done.countDown();
            });
            if (i % 1000 == 0) {
                Thread.onSpinWait(); // let the drainer empty the queue now and then, so it stops and restarts
            }
        }
        assertTrue(done.await(10, TimeUnit.SECONDS), "every event ran");
        assertEquals(0, overlaps.get(), "no two events ran at once");
        for (int i = 0; i < count; i++) {
            assertEquals(i, ran.get(i), "event " + i + " ran in order");
        }
    }

    @Test
    void aFailingEventDoesNotStopTheRest() throws InterruptedException {
        var queue = new NativeEventQueue("test-events");
        var done = new CountDownLatch(1);
        queue.submit(() -> {
            throw new IllegalStateException("expected by the test");
        });
        queue.submit(done::countDown);
        assertTrue(done.await(5, TimeUnit.SECONDS));
    }

    @Test
    void eventsQueuedAfterTheQueueEmptiedStillRun() throws InterruptedException {
        var queue = new NativeEventQueue("test-events");
        for (int round = 0; round < 200; round++) {
            var done = new CountDownLatch(1);
            queue.submit(done::countDown);
            assertTrue(done.await(5, TimeUnit.SECONDS), "round " + round);
        }
    }
}
