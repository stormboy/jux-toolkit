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

package xss.it.jux.dom;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link DomRect}.
 */
class DomRectTest {

    @Test
    void contains_pointInside_returnsTrue() {
        // rect at (10,10), size 100x50, top=10, right=110, bottom=60, left=10
        DomRect rect = new DomRect(10, 10, 100, 50, 10, 110, 60, 10);

        assertTrue(rect.contains(50, 30));
    }

    @Test
    void contains_pointOutside_returnsFalse() {
        DomRect rect = new DomRect(10, 10, 100, 50, 10, 110, 60, 10);

        assertFalse(rect.contains(200, 200));
    }

    @Test
    void contains_pointOnEdge_returnsTrue() {
        DomRect rect = new DomRect(10, 10, 100, 50, 10, 110, 60, 10);

        assertTrue(rect.contains(10, 10));   // top-left corner
        assertTrue(rect.contains(110, 60));  // bottom-right corner
    }

    @Test
    void isEmpty_zeroSize_returnsTrue() {
        DomRect rect = new DomRect(5, 5, 0, 0, 5, 5, 5, 5);

        assertTrue(rect.isEmpty());
    }

    @Test
    void isEmpty_nonZero_returnsFalse() {
        DomRect rect = new DomRect(0, 0, 100, 50, 0, 100, 50, 0);

        assertFalse(rect.isEmpty());
    }

    @Test
    void centerX_returnsMiddle() {
        DomRect rect = new DomRect(10, 20, 100, 50, 20, 110, 70, 10);

        assertEquals(60.0, rect.centerX());
    }

    @Test
    void centerY_returnsMiddle() {
        DomRect rect = new DomRect(10, 20, 100, 50, 20, 110, 70, 10);

        assertEquals(45.0, rect.centerY());
    }

    @Test
    void zero_allFieldsZero() {
        DomRect zero = DomRect.ZERO;

        assertEquals(0, zero.x());
        assertEquals(0, zero.y());
        assertEquals(0, zero.width());
        assertEquals(0, zero.height());
        assertEquals(0, zero.top());
        assertEquals(0, zero.right());
        assertEquals(0, zero.bottom());
        assertEquals(0, zero.left());
        assertTrue(zero.isEmpty());
    }
}
