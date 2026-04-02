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

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link DomWriteQueue}.
 */
class DomWriteQueueTest {

    @Test
    void enqueue_singleStatement_pendingCountOne() {
        DomWriteQueue queue = new DomWriteQueue();

        queue.enqueue("el.click()");

        assertEquals(1, queue.pendingCount());
    }

    @Test
    void enqueue_multipleStatements_pendingCountCorrect() {
        DomWriteQueue queue = new DomWriteQueue();

        queue.enqueue("el.click()");
        queue.enqueue("el.focus()");
        queue.enqueue("el.blur()");

        assertEquals(3, queue.pendingCount());
    }

    @Test
    void buildScript_singleStatement_containsStatement() {
        DomWriteQueue queue = new DomWriteQueue();
        queue.enqueue("el.click()");

        String script = queue.buildScript();

        assertTrue(script.contains("el.click()"));
        assertTrue(script.startsWith("(function(){"));
        assertTrue(script.endsWith("})();"));
    }

    @Test
    void buildScript_multipleStatements_containsAll() {
        DomWriteQueue queue = new DomWriteQueue();
        queue.enqueue("el.click()");
        queue.enqueue("el.focus()");

        String script = queue.buildScript();

        assertTrue(script.contains("el.click()"));
        assertTrue(script.contains("el.focus()"));
    }

    @Test
    void buildScript_emptyQueue_returnsEmptyOrMinimal() {
        DomWriteQueue queue = new DomWriteQueue();

        String script = queue.buildScript();

        // Should produce a valid IIFE wrapper even when empty
        assertEquals("(function(){})();", script);
    }

    @Test
    void clear_afterEnqueue_pendingCountZero() {
        DomWriteQueue queue = new DomWriteQueue();
        queue.enqueue("el.click()");
        queue.enqueue("el.focus()");

        queue.clear();

        assertEquals(0, queue.pendingCount());
    }

    @Test
    void pendingCount_afterFlush_returnsZero() {
        DomWriteQueue queue = new DomWriteQueue();
        queue.enqueue("el.click()");
        queue.enqueue("el.focus()");

        // Simulate flush: buildScript + clear
        String script = queue.buildScript();
        queue.clear();

        assertNotNull(script);
        assertEquals(0, queue.pendingCount());
    }
}
