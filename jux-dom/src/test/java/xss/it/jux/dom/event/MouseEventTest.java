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

package xss.it.jux.dom.event;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link MouseEvent}.
 */
class MouseEventTest {

    private MouseEvent createClick(double clientX, double clientY, int button,
                                   boolean ctrlKey, boolean shiftKey) {
        return new MouseEvent(
                MouseEvent.CLICK, "source", "#target", System.currentTimeMillis(),
                clientX, clientY,
                10.0, 20.0,
                30.0, 40.0,
                button, 1,
                ctrlKey, shiftKey, false, false
        );
    }

    @Test
    void getClientX_returnsCoordinate() {
        MouseEvent event = createClick(100.5, 200.0, 0, false, false);

        assertEquals(100.5, event.getClientX());
    }

    @Test
    void getClientY_returnsCoordinate() {
        MouseEvent event = createClick(100.0, 250.75, 0, false, false);

        assertEquals(250.75, event.getClientY());
    }

    @Test
    void getButton_returnsButton() {
        MouseEvent event = createClick(0, 0, 2, false, false);

        assertEquals(2, event.getButton());
    }

    @Test
    void isCtrlKey_pressed_returnsTrue() {
        MouseEvent event = createClick(0, 0, 0, true, false);

        assertTrue(event.isCtrlKey());
    }

    @Test
    void isShiftKey_pressed_returnsTrue() {
        MouseEvent event = createClick(0, 0, 0, false, true);

        assertTrue(event.isShiftKey());
    }

    @Test
    void getEventType_click_returnsClick() {
        MouseEvent event = createClick(0, 0, 0, false, false);

        assertSame(MouseEvent.CLICK, event.getEventType());
    }
}
