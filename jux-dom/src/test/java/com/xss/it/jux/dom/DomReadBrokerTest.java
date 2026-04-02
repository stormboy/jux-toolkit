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

import org.junit.jupiter.api.Test;
import xss.it.jux.core.exception.JuxDomException;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link DomReadBroker}.
 */
class DomReadBrokerTest {

    @Test
    void execute_deliverResult_returnsValue() throws Exception {
        String readId = DomReadBroker.generateReadId();
        var result = new AtomicReference<String>();
        var latch = new CountDownLatch(1);

        // Run execute on a virtual thread (it blocks until deliver is called)
        Thread.startVirtualThread(() -> {
            result.set(DomReadBroker.execute(readId, "test-expr", js -> {
                // Simulate async JS response: deliver the result from another thread
                Thread.startVirtualThread(() -> DomReadBroker.deliver(readId, "hello"));
            }));
            latch.countDown();
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS), "execute should have returned");
        assertEquals("hello", result.get());
    }

    @Test
    void execute_deliverEmptyString_returnsNull() throws Exception {
        String readId = DomReadBroker.generateReadId();
        var result = new AtomicReference<String>("sentinel");
        var latch = new CountDownLatch(1);

        Thread.startVirtualThread(() -> {
            result.set(DomReadBroker.execute(readId, "test-expr", js -> {
                Thread.startVirtualThread(() -> DomReadBroker.deliver(readId, ""));
            }));
            latch.countDown();
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));
        assertNull(result.get(), "Empty string from JS should map to null");
    }

    @Test
    void execute_deliverNull_returnsNull() throws Exception {
        String readId = DomReadBroker.generateReadId();
        var result = new AtomicReference<String>("sentinel");
        var latch = new CountDownLatch(1);

        Thread.startVirtualThread(() -> {
            result.set(DomReadBroker.execute(readId, "test-expr", js -> {
                Thread.startVirtualThread(() -> DomReadBroker.deliver(readId, null));
            }));
            latch.countDown();
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));
        assertNull(result.get(), "null from JS should map to null");
    }

    @Test
    void deliver_unknownReadId_doesNotThrow() {
        // Delivering to a non-existent read ID should be a no-op
        assertDoesNotThrow(() -> DomReadBroker.deliver("non-existent-id", "value"));
    }

    @Test
    void pendingCount_noPending_returnsZero() {
        assertEquals(0, DomReadBroker.pendingCount());
    }

    @Test
    void generateReadId_uniqueIds() {
        String id1 = DomReadBroker.generateReadId();
        String id2 = DomReadBroker.generateReadId();

        assertNotNull(id1);
        assertNotNull(id2);
        assertNotEquals(id1, id2);
    }

    @Test
    void execute_pendingCountIncrementsDuringRead() throws Exception {
        String readId = DomReadBroker.generateReadId();
        var evaluatorCalled = new CountDownLatch(1);
        var deliverGate = new CountDownLatch(1);
        var done = new CountDownLatch(1);

        Thread.startVirtualThread(() -> {
            DomReadBroker.execute(readId, "expr", js -> {
                evaluatorCalled.countDown();
                try {
                    // Wait until test has checked pendingCount
                    deliverGate.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException _) {}
                Thread.startVirtualThread(() -> DomReadBroker.deliver(readId, "ok"));
            });
            done.countDown();
        });

        // Wait for evaluator to be called (read is now pending)
        assertTrue(evaluatorCalled.await(3, TimeUnit.SECONDS));
        assertTrue(DomReadBroker.pendingCount() >= 1, "Should have at least 1 pending read");

        // Release the deliver
        deliverGate.countDown();
        assertTrue(done.await(3, TimeUnit.SECONDS));
    }

    @Test
    void execute_cleansPendingAfterCompletion() throws Exception {
        String readId = DomReadBroker.generateReadId();
        var latch = new CountDownLatch(1);

        Thread.startVirtualThread(() -> {
            DomReadBroker.execute(readId, "expr", js -> {
                Thread.startVirtualThread(() -> DomReadBroker.deliver(readId, "done"));
            });
            latch.countDown();
        });

        assertTrue(latch.await(3, TimeUnit.SECONDS));
        // Give a moment for cleanup
        Thread.sleep(50);
        assertEquals(0, DomReadBroker.pendingCount());
    }

    @Test
    void execute_concurrentReads_eachGetsOwnResult() throws Exception {
        int count = 10;
        String[] results = new String[count];
        var latch = new CountDownLatch(count);

        for (int i = 0; i < count; i++) {
            int idx = i;
            String readId = DomReadBroker.generateReadId();
            String expectedValue = "result-" + idx;

            Thread.startVirtualThread(() -> {
                results[idx] = DomReadBroker.execute(readId, "expr-" + idx, js -> {
                    Thread.startVirtualThread(() ->
                        DomReadBroker.deliver(readId, expectedValue));
                });
                latch.countDown();
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS), "All reads should complete");

        for (int i = 0; i < count; i++) {
            assertEquals("result-" + i, results[i],
                    "Read " + i + " should get its own result");
        }
    }
}
