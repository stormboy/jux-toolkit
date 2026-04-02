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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import xss.it.jux.dom.event.DomEvent;
import xss.it.jux.dom.event.MouseEvent;
import xss.it.jux.dom.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link ListenerRegistry}.
 */
class ListenerRegistryTest {

    private ListenerRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new ListenerRegistry();
    }

    @Test
    void register_returnsUniqueListenerId() {
        String id1 = registry.register("#btn", MouseEvent.CLICK, e -> {});
        String id2 = registry.register("#btn", MouseEvent.CLICK, e -> {});

        assertNotNull(id1);
        assertNotNull(id2);
        assertNotEquals(id1, id2);
    }

    @Test
    void register_incrementsCount() {
        registry.register("#btn", MouseEvent.CLICK, e -> {});

        assertEquals(1, registry.count());
    }

    @Test
    void register_multipleForSameSelector_allCounted() {
        registry.register("#btn", MouseEvent.CLICK, e -> {});
        registry.register("#btn", MouseEvent.DBLCLICK, e -> {});
        registry.register("#btn", KeyEvent.KEYDOWN, e -> {});

        assertEquals(3, registry.count());
    }

    @Test
    void unregister_validId_decrementsCount() {
        String id = registry.register("#btn", MouseEvent.CLICK, e -> {});

        registry.unregister(id);

        assertEquals(0, registry.count());
    }

    @Test
    void unregister_unknownId_doesNotThrow() {
        assertDoesNotThrow(() -> registry.unregister("non-existent-id"));
    }

    @Test
    void unregister_alsoUnregistersFromDispatcher() {
        String id = registry.register("#btn", MouseEvent.CLICK, e -> {});

        assertEquals(1, registry.dispatcher().registeredCount());

        registry.unregister(id);

        assertEquals(0, registry.dispatcher().registeredCount());
    }

    @Test
    void unregisterAll_removesAllForSelector() {
        registry.register("#btn", MouseEvent.CLICK, e -> {});
        registry.register("#btn", MouseEvent.DBLCLICK, e -> {});
        registry.register(".other", KeyEvent.KEYDOWN, e -> {});

        registry.unregisterAll("#btn");

        assertEquals(1, registry.count(), "Only .other should remain");
    }

    @Test
    void unregisterAll_unknownSelector_doesNotThrow() {
        assertDoesNotThrow(() -> registry.unregisterAll("#non-existent"));
    }

    @Test
    void unregisterAll_alsoUnregistersFromDispatcher() {
        registry.register("#btn", MouseEvent.CLICK, e -> {});
        registry.register("#btn", MouseEvent.DBLCLICK, e -> {});

        assertEquals(2, registry.dispatcher().registeredCount());

        registry.unregisterAll("#btn");

        assertEquals(0, registry.dispatcher().registeredCount());
    }

    @Test
    void clear_removesAll() {
        registry.register("#a", MouseEvent.CLICK, e -> {});
        registry.register("#b", KeyEvent.KEYDOWN, e -> {});
        registry.register("#c", DomEvent.ANY, e -> {});

        registry.clear();

        assertEquals(0, registry.count());
        assertEquals(0, registry.dispatcher().registeredCount());
    }

    @Test
    void register_registersInDispatcher() {
        assertEquals(0, registry.dispatcher().registeredCount());

        registry.register("#btn", MouseEvent.CLICK, e -> {});

        assertEquals(1, registry.dispatcher().registeredCount());
    }

    @Test
    void separateInstances_areIsolated() {
        ListenerRegistry other = new ListenerRegistry();

        registry.register("#btn", MouseEvent.CLICK, e -> {});

        assertEquals(1, registry.count());
        assertEquals(0, other.count());
        assertEquals(1, registry.dispatcher().registeredCount());
        assertEquals(0, other.dispatcher().registeredCount());
    }
}
