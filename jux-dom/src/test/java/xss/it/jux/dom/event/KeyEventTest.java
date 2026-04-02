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
 * Tests for {@link KeyEvent}.
 */
class KeyEventTest {

    private KeyEvent createKeyEvent(String key, String code, int keyCode, boolean repeat) {
        return new KeyEvent(
                KeyEvent.KEYDOWN, "source", "#input", System.currentTimeMillis(),
                key, code, keyCode, repeat,
                false, false, false, false
        );
    }

    @Test
    void getKey_returnsKeyName() {
        KeyEvent event = createKeyEvent("Enter", "Enter", 13, false);

        assertEquals("Enter", event.getKey());
    }

    @Test
    void getCode_returnsCode() {
        KeyEvent event = createKeyEvent("a", "KeyA", 65, false);

        assertEquals("KeyA", event.getCode());
    }

    @Test
    void isRepeat_true_returnsTrue() {
        KeyEvent event = createKeyEvent("a", "KeyA", 65, true);

        assertTrue(event.isRepeat());
    }

    @Test
    void getKeyCode_returnsCode() {
        KeyEvent event = createKeyEvent("Enter", "Enter", 13, false);

        assertEquals(13, event.getKeyCode());
    }
}
