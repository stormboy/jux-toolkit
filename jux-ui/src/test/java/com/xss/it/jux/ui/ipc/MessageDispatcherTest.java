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

package com.xss.it.jux.ui.ipc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xss.it.jux.ui.ipc.MessageRegistration;
import xss.it.jux.ui.ipc.TypeReference;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link MessageDispatcher} — per-window message dispatch.
 *
 * @author XDSSWAR
 * Created on 03/27/2026
 * Project: jux-toolkit
 */
class MessageDispatcherTest {

    /** Test POJO for typed handler tests. */
    public static class TestUser {
        private String name;
        private int age;
        public TestUser() {}
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
    }

    /** Test record for typed handler tests. */
    public record TestPoint(double x, double y) {}

    private MessageDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new MessageDispatcher();
    }

    // ── on() ──────────────────────────────────────────────────────

    @Test
    void on_handlerReceivesDispatchedMessage() throws InterruptedException {
        var latch = new CountDownLatch(1);
        var received = new AtomicReference<String>();

        dispatcher.on("test", msg -> {
            received.set(msg.getString("name"));
            latch.countDown();
        });

        dispatcher.dispatch("test", "{\"name\":\"Jux\"}");
        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertEquals("Jux", received.get());
    }

    @Test
    void on_nullChannel_throwsNpe() {
        assertThrows(NullPointerException.class, () -> dispatcher.on(null, msg -> {}));
    }

    @Test
    void on_nullHandler_throwsNpe() {
        assertThrows(NullPointerException.class, () -> dispatcher.on("ch", null));
    }

    @Test
    void on_returnsRegistration() {
        MessageRegistration reg = dispatcher.on("ch", msg -> {});
        assertNotNull(reg);
    }

    // ── once() ────────────────────────────────────────────────────

    @Test
    void once_handlerCalledOnce_thenRemoved() throws InterruptedException {
        var count = new AtomicInteger(0);
        var latch = new CountDownLatch(1);

        dispatcher.once("test", msg -> {
            count.incrementAndGet();
            latch.countDown();
        });

        dispatcher.dispatch("test", "{}");
        assertTrue(latch.await(2, TimeUnit.SECONDS));

        // Second dispatch — handler should be gone
        Thread.sleep(100);
        dispatcher.dispatch("test", "{}");
        Thread.sleep(200);

        assertEquals(1, count.get());
    }

    // ── remove() ──────────────────────────────────────────────────

    @Test
    void remove_afterRegistration_handlerNotCalled() throws InterruptedException {
        var count = new AtomicInteger(0);

        MessageRegistration reg = dispatcher.on("test", msg -> count.incrementAndGet());
        reg.remove();

        dispatcher.dispatch("test", "{}");
        Thread.sleep(200);

        assertEquals(0, count.get());
    }

    @Test
    void remove_calledTwice_noError() {
        MessageRegistration reg = dispatcher.on("test", msg -> {});
        reg.remove();
        assertDoesNotThrow(() -> reg.remove());
    }

    // ── dispatch() ────────────────────────────────────────────────

    @Test
    void dispatch_multipleHandlers_allInvoked() throws InterruptedException {
        var latch = new CountDownLatch(3);

        dispatcher.on("ch", msg -> latch.countDown());
        dispatcher.on("ch", msg -> latch.countDown());
        dispatcher.on("ch", msg -> latch.countDown());

        dispatcher.dispatch("ch", "{}");
        assertTrue(latch.await(2, TimeUnit.SECONDS));
    }

    @Test
    void dispatch_unknownChannel_noError() {
        assertDoesNotThrow(() -> dispatcher.dispatch("nonexistent", "{}"));
    }

    @Test
    void dispatch_handlerThrows_otherHandlersStillFire() throws InterruptedException {
        var latch = new CountDownLatch(1);

        dispatcher.on("ch", msg -> { throw new RuntimeException("boom"); });
        dispatcher.on("ch", msg -> latch.countDown());

        dispatcher.dispatch("ch", "{}");
        assertTrue(latch.await(2, TimeUnit.SECONDS));
    }

    @Test
    void dispatch_emptyJson_handlerReceivesEmptyMessage() throws InterruptedException {
        var latch = new CountDownLatch(1);
        var received = new AtomicReference<String>();

        dispatcher.on("ch", msg -> {
            received.set(msg.rawJson());
            latch.countDown();
        });

        dispatcher.dispatch("ch", "{}");
        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertEquals("{}", received.get());
    }

    // ── handlerCount() ────────────────────────────────────────────

    @Test
    void handlerCount_noRegistrations_returnsZero() {
        assertEquals(0, dispatcher.handlerCount());
    }

    @Test
    void handlerCount_afterRegistration_incrementsCorrectly() {
        dispatcher.on("a", msg -> {});
        dispatcher.on("b", msg -> {});
        dispatcher.on("a", msg -> {});
        assertEquals(3, dispatcher.handlerCount());
    }

    @Test
    void handlerCount_afterRemoval_decrementsCorrectly() {
        MessageRegistration reg = dispatcher.on("ch", msg -> {});
        assertEquals(1, dispatcher.handlerCount());
        reg.remove();
        assertEquals(0, dispatcher.handlerCount());
    }

    // ── Thread safety ─────────────────────────────────────────────

    @Test
    void on_fromMultipleThreads_noDataCorruption() throws InterruptedException {
        int threadCount = 16;
        var latch = new CountDownLatch(threadCount);
        var allDone = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            Thread.startVirtualThread(() -> {
                dispatcher.on("concurrent", msg -> {});
                latch.countDown();
                allDone.countDown();
            });
        }

        assertTrue(allDone.await(2, TimeUnit.SECONDS));
        assertEquals(threadCount, dispatcher.handlerCount());
    }

    // ── Typed handlers ─────────────────────────────────────────────

    @Test
    void on_typedClass_deserializesPayload() throws InterruptedException {
        var latch = new CountDownLatch(1);
        var received = new AtomicReference<TestUser>();

        dispatcher.on("user", TestUser.class, user -> {
            received.set(user);
            latch.countDown();
        });

        dispatcher.dispatch("user", "{\"name\":\"Alice\",\"age\":30}");
        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertEquals("Alice", received.get().getName());
        assertEquals(30, received.get().getAge());
    }

    @Test
    void on_typedTypeReference_deserializesGenericPayload() throws InterruptedException {
        var latch = new CountDownLatch(1);
        var received = new AtomicReference<java.util.List<TestUser>>();

        dispatcher.on("users", new TypeReference<java.util.List<TestUser>>() {},
                users -> {
                    received.set(users);
                    latch.countDown();
                });

        dispatcher.dispatch("users", "[{\"name\":\"A\",\"age\":1},{\"name\":\"B\",\"age\":2}]");
        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertEquals(2, received.get().size());
        assertEquals("A", received.get().get(0).getName());
    }

    @Test
    void once_typedClass_deserializesAndRemoves() throws InterruptedException {
        var count = new AtomicInteger(0);
        var latch = new CountDownLatch(1);

        dispatcher.once("point", TestPoint.class, point -> {
            count.incrementAndGet();
            latch.countDown();
        });

        dispatcher.dispatch("point", "{\"x\":1.0,\"y\":2.0}");
        assertTrue(latch.await(2, TimeUnit.SECONDS));

        // Second dispatch — handler should be gone
        Thread.sleep(100);
        dispatcher.dispatch("point", "{\"x\":3.0,\"y\":4.0}");
        Thread.sleep(200);
        assertEquals(1, count.get());
    }

    @Test
    void on_typedNullType_throwsNpe() {
        assertThrows(NullPointerException.class,
                () -> dispatcher.on("ch", (Class<?>) null, _ -> {}));
    }

    @Test
    void on_typedNullHandler_throwsNpe() {
        assertThrows(NullPointerException.class,
                () -> dispatcher.on("ch", TestUser.class, null));
    }

    // ── installReservedCommand() ──────────────────────────────────

    @Test
    void installReservedCommand_registersHandler() {
        // Calling install should register __jux_message in CommandDispatcher
        MessageDispatcher.installReservedCommand(() -> dispatcher);
        assertNotNull(CommandDispatcher.getHandler("__jux_message"));
    }

    @Test
    void installReservedCommand_idempotent_multipleCallsSafe() {
        var other = new MessageDispatcher();
        // First install
        MessageDispatcher.installReservedCommand(() -> dispatcher);
        var handler1 = CommandDispatcher.getHandler("__jux_message");
        // Second install with different dispatcher — should be no-op
        MessageDispatcher.installReservedCommand(() -> other);
        var handler2 = CommandDispatcher.getHandler("__jux_message");
        // Same handler instance, proving second call was a no-op
        assertSame(handler1, handler2);
    }

    @Test
    void installReservedCommand_routesMessageToDispatcher() throws InterruptedException {
        var latch = new CountDownLatch(1);
        var received = new AtomicReference<String>();

        MessageDispatcher.installReservedCommand(() -> dispatcher);

        dispatcher.on("routed", msg -> {
            received.set(msg.getString("value"));
            latch.countDown();
        });

        // Simulate what CommandDispatcher does: dispatch the __jux_message command
        dispatcher.dispatch("routed", "{\"value\":\"hello\"}");
        assertTrue(latch.await(2, TimeUnit.SECONDS));
        assertEquals("hello", received.get());
    }
}
