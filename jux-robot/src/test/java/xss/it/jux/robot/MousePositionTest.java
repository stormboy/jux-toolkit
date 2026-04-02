/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link MousePosition} record.
 */
class MousePositionTest {

    @Test
    void constructor_validCoords_storesValues() {
        var pos = new MousePosition(100, 200);
        assertEquals(100, pos.x());
        assertEquals(200, pos.y());
    }

    @Test
    void constructor_negativeCoords_allowed() {
        // Multi-monitor setups can have negative coordinates
        var pos = new MousePosition(-500, -300);
        assertEquals(-500, pos.x());
        assertEquals(-300, pos.y());
    }

    @Test
    void constructor_zeroCoords_allowed() {
        var pos = new MousePosition(0, 0);
        assertEquals(0, pos.x());
        assertEquals(0, pos.y());
    }

    @Test
    void equals_sameCoords_returnsTrue() {
        var a = new MousePosition(50, 75);
        var b = new MousePosition(50, 75);
        assertEquals(a, b);
    }

    @Test
    void equals_differentCoords_returnsFalse() {
        var a = new MousePosition(50, 75);
        var b = new MousePosition(51, 75);
        assertNotEquals(a, b);
    }

    @Test
    void hashCode_sameCoords_sameHash() {
        var a = new MousePosition(100, 200);
        var b = new MousePosition(100, 200);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void toString_containsCoordinates() {
        var pos = new MousePosition(42, 99);
        String str = pos.toString();
        assertTrue(str.contains("42"));
        assertTrue(str.contains("99"));
    }
}
