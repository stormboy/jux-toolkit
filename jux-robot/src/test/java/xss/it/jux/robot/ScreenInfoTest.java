/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link ScreenInfo} record.
 */
class ScreenInfoTest {

    @Test
    void constructor_validParams_storesAll() {
        var info = new ScreenInfo(0, 0, 0, 1920, 1080, 1.0, true);
        assertEquals(0, info.index());
        assertEquals(0, info.x());
        assertEquals(0, info.y());
        assertEquals(1920, info.width());
        assertEquals(1080, info.height());
        assertEquals(1.0, info.scaleFactor());
        assertTrue(info.primary());
    }

    @Test
    void constructor_secondaryMonitor_notPrimary() {
        var info = new ScreenInfo(1, 1920, 0, 2560, 1440, 1.5, false);
        assertEquals(1, info.index());
        assertEquals(1920, info.x());
        assertFalse(info.primary());
    }

    @Test
    void constructor_negativePosition_allowed() {
        // Monitor to the left of primary
        var info = new ScreenInfo(1, -1920, 0, 1920, 1080, 1.0, false);
        assertEquals(-1920, info.x());
    }

    @Test
    void constructor_hiDpiScale_storesCorrectly() {
        var info = new ScreenInfo(0, 0, 0, 3840, 2160, 2.0, true);
        assertEquals(2.0, info.scaleFactor());
    }

    @Test
    void equals_sameValues_returnsTrue() {
        var a = new ScreenInfo(0, 0, 0, 1920, 1080, 1.0, true);
        var b = new ScreenInfo(0, 0, 0, 1920, 1080, 1.0, true);
        assertEquals(a, b);
    }

    @Test
    void equals_differentWidth_returnsFalse() {
        var a = new ScreenInfo(0, 0, 0, 1920, 1080, 1.0, true);
        var b = new ScreenInfo(0, 0, 0, 2560, 1080, 1.0, true);
        assertNotEquals(a, b);
    }

    @Test
    void toString_containsDimensions() {
        var info = new ScreenInfo(0, 0, 0, 1920, 1080, 1.0, true);
        String str = info.toString();
        assertTrue(str.contains("1920"));
        assertTrue(str.contains("1080"));
        assertTrue(str.contains("primary"));
    }

    @Test
    void toString_secondary_doesNotContainPrimary() {
        var info = new ScreenInfo(1, 0, 0, 1920, 1080, 1.0, false);
        String str = info.toString();
        assertFalse(str.contains("primary"));
    }
}
