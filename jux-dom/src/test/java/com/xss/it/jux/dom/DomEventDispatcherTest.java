/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 *
 * Jux Toolkit is dual-licensed:
 *   - AGPL-3.0 for open-source use (see LICENSE)
 *   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
 *
 * Unless you have a commercial license, you must comply with the AGPL-3.0.
 */

package com.xss.it.jux.dom;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.EventHandler;
import xss.it.jux.dom.event.MouseEvent;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link DomEventDispatcher}.
 */
class DomEventDispatcherTest {

    private DomEventDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new DomEventDispatcher();
    }

    @AfterEach
    void cleanup() {
        dispatcher.clear();
    }

    @Test
    void register_incrementsCount() {
        dispatcher.register("listener-1", e -> {}, MouseEvent.CLICK);

        assertEquals(1, dispatcher.registeredCount());
    }

    @Test
    void unregister_decrementsCount() {
        dispatcher.register("listener-1", e -> {}, MouseEvent.CLICK);
        dispatcher.unregister("listener-1");

        assertEquals(0, dispatcher.registeredCount());
    }

    @Test
    void unregister_unknownId_doesNotThrow() {
        assertDoesNotThrow(() -> dispatcher.unregister("non-existent"));
    }

    @Test
    void dispatch_registeredHandler_handlerInvoked() throws Exception {
        var latch = new CountDownLatch(1);
        var received = new AtomicReference<DomEvent>();

        dispatcher.register("listener-1", e -> {
            received.set(e);
            latch.countDown();
        }, MouseEvent.CLICK);

        DomEvent event = new MouseEvent(
                MouseEvent.CLICK, "test", "#btn", System.currentTimeMillis(),
                10, 20, 5, 10, 10, 20, 0, 1, false, false, false, false);

        dispatcher.dispatch("listener-1", event);

        assertTrue(latch.await(2, TimeUnit.SECONDS), "Handler should be invoked");
        assertSame(event, received.get());
    }

    @Test
    void dispatch_unknownListener_silentlyDropped() {
        DomEvent event = new DomEvent(DomEvent.ANY, "test", "#btn", 0);

        // Should not throw
        assertDoesNotThrow(() -> dispatcher.dispatch("non-existent", event));
    }

    @Test
    void dispatch_handlerThrows_doesNotCrashDispatcher() throws Exception {
        var secondLatch = new CountDownLatch(1);

        // Register a handler that throws
        dispatcher.register("thrower", e -> {
            throw new RuntimeException("boom");
        }, DomEvent.ANY);

        // Register a second handler to verify dispatcher still works
        dispatcher.register("healthy", e -> {
            secondLatch.countDown();
        }, DomEvent.ANY);

        DomEvent event = new DomEvent(DomEvent.ANY, "test", "#x", 0);

        dispatcher.dispatch("thrower", event);
        dispatcher.dispatch("healthy", event);

        assertTrue(secondLatch.await(2, TimeUnit.SECONDS),
                "Healthy handler should still fire after another handler throws");
    }

    @Test
    void dispatch_runsOnVirtualThread() throws Exception {
        var latch = new CountDownLatch(1);
        var threadRef = new AtomicReference<Thread>();

        dispatcher.register("vthread-check", e -> {
            threadRef.set(Thread.currentThread());
            latch.countDown();
        }, DomEvent.ANY);

        dispatcher.dispatch("vthread-check",
                new DomEvent(DomEvent.ANY, "test", "#x", 0));

        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertTrue(threadRef.get().isVirtual(),
                "Handler should run on a virtual thread");
    }

    @Test
    void clear_removesAllHandlers() {
        dispatcher.register("a", e -> {}, DomEvent.ANY);
        dispatcher.register("b", e -> {}, DomEvent.ANY);
        dispatcher.register("c", e -> {}, DomEvent.ANY);

        dispatcher.clear();

        assertEquals(0, dispatcher.registeredCount());
    }

    @Test
    void register_sameId_replacesHandler() throws Exception {
        var latch = new CountDownLatch(1);
        var which = new AtomicReference<String>();

        dispatcher.register("dup", e -> which.set("first"), DomEvent.ANY);
        dispatcher.register("dup", e -> {
            which.set("second");
            latch.countDown();
        }, DomEvent.ANY);

        dispatcher.dispatch("dup",
                new DomEvent(DomEvent.ANY, "test", "#x", 0));

        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertEquals("second", which.get(), "Second registration should replace first");
        assertEquals(1, dispatcher.registeredCount());
    }
}
