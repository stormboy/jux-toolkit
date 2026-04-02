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
 * Tests for {@link KeyCode}.
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class KeyCodeTest {

    // ── Basic enum properties ───────────────────────────────────────

    @Test
    void getKey_enter_returnsEnterString() {
        assertEquals("Enter", KeyCode.ENTER.getKey());
    }

    @Test
    void getCode_enter_returns13() {
        assertEquals(13, KeyCode.ENTER.getCode());
    }

    @Test
    void getKey_space_returnsSpaceChar() {
        assertEquals(" ", KeyCode.SPACE.getKey());
    }

    @Test
    void getCode_space_returns32() {
        assertEquals(32, KeyCode.SPACE.getCode());
    }

    @Test
    void getKey_letterA_returnsLowercase() {
        assertEquals("a", KeyCode.A.getKey());
    }

    @Test
    void getCode_letterA_returns65() {
        assertEquals(65, KeyCode.A.getCode());
    }

    // ── fromKeyCode() ───────────────────────────────────────────────

    @Test
    void fromKeyCode_13_returnsEnter() {
        assertEquals(KeyCode.ENTER, KeyCode.fromKeyCode(13));
    }

    @Test
    void fromKeyCode_27_returnsEscape() {
        assertEquals(KeyCode.ESCAPE, KeyCode.fromKeyCode(27));
    }

    @Test
    void fromKeyCode_65_returnsA() {
        assertEquals(KeyCode.A, KeyCode.fromKeyCode(65));
    }

    @Test
    void fromKeyCode_112_returnsF1() {
        assertEquals(KeyCode.F1, KeyCode.fromKeyCode(112));
    }

    @Test
    void fromKeyCode_unknownCode_returnsUndefined() {
        assertEquals(KeyCode.UNDEFINED, KeyCode.fromKeyCode(999));
    }

    @Test
    void fromKeyCode_zero_returnsUndefined() {
        assertEquals(KeyCode.UNDEFINED, KeyCode.fromKeyCode(0));
    }

    // ── fromKey() ───────────────────────────────────────────────────

    @Test
    void fromKey_enterString_returnsEnter() {
        assertEquals(KeyCode.ENTER, KeyCode.fromKey("Enter"));
    }

    @Test
    void fromKey_caseInsensitive_returnsMatch() {
        assertEquals(KeyCode.ENTER, KeyCode.fromKey("enter"));
        assertEquals(KeyCode.ESCAPE, KeyCode.fromKey("ESCAPE"));
        assertEquals(KeyCode.TAB, KeyCode.fromKey("tab"));
    }

    @Test
    void fromKey_arrowKeys_returnCorrectCodes() {
        assertEquals(KeyCode.ARROW_LEFT, KeyCode.fromKey("ArrowLeft"));
        assertEquals(KeyCode.ARROW_UP, KeyCode.fromKey("ArrowUp"));
        assertEquals(KeyCode.ARROW_RIGHT, KeyCode.fromKey("ArrowRight"));
        assertEquals(KeyCode.ARROW_DOWN, KeyCode.fromKey("ArrowDown"));
    }

    @Test
    void fromKey_null_returnsUndefined() {
        assertEquals(KeyCode.UNDEFINED, KeyCode.fromKey(null));
    }

    @Test
    void fromKey_unknownKey_returnsUndefined() {
        assertEquals(KeyCode.UNDEFINED, KeyCode.fromKey("NonExistentKey"));
    }

    // ── match() ─────────────────────────────────────────────────────

    @Test
    void match_matchingEvent_returnsTrue() {
        KeyEvent event = createKeyEvent(13);
        assertTrue(KeyCode.ENTER.match(event));
    }

    @Test
    void match_nonMatchingEvent_returnsFalse() {
        KeyEvent event = createKeyEvent(27);
        assertFalse(KeyCode.ENTER.match(event));
    }

    // ── KeyEvent.keyCode() ──────────────────────────────────────────

    @Test
    void keyEvent_keyCode_returnsEnum() {
        KeyEvent event = createKeyEvent(13);
        assertEquals(KeyCode.ENTER, event.keyCode());
    }

    @Test
    void keyEvent_keyCode_unknownCode_returnsUndefined() {
        KeyEvent event = createKeyEvent(999);
        assertEquals(KeyCode.UNDEFINED, event.keyCode());
    }

    // ── KeyEvent.is() ───────────────────────────────────────────────

    @Test
    void keyEvent_is_matchingCode_returnsTrue() {
        KeyEvent event = createKeyEvent(27);
        assertTrue(event.is(KeyCode.ESCAPE));
    }

    @Test
    void keyEvent_is_nonMatchingCode_returnsFalse() {
        KeyEvent event = createKeyEvent(27);
        assertFalse(event.is(KeyCode.ENTER));
    }

    // ── Coverage of all key groups ──────────────────────────────────

    @Test
    void functionKeys_haveSequentialCodes() {
        assertEquals(112, KeyCode.F1.getCode());
        assertEquals(113, KeyCode.F2.getCode());
        assertEquals(114, KeyCode.F3.getCode());
        assertEquals(123, KeyCode.F12.getCode());
    }

    @Test
    void digitKeys_haveCorrectCodes() {
        assertEquals(48, KeyCode.DIGIT_0.getCode());
        assertEquals(57, KeyCode.DIGIT_9.getCode());
    }

    @Test
    void numpadKeys_haveCorrectCodes() {
        assertEquals(96, KeyCode.NUMPAD_0.getCode());
        assertEquals(105, KeyCode.NUMPAD_9.getCode());
        assertEquals(106, KeyCode.NUMPAD_MULTIPLY.getCode());
        assertEquals(111, KeyCode.NUMPAD_DIVIDE.getCode());
    }

    @Test
    void modifierKeys_haveCorrectCodes() {
        assertEquals(16, KeyCode.SHIFT.getCode());
        assertEquals(17, KeyCode.CONTROL.getCode());
        assertEquals(18, KeyCode.ALT.getCode());
        assertEquals(91, KeyCode.META.getCode());
    }

    @Test
    void toString_includesNameAndValues() {
        String str = KeyCode.ENTER.toString();
        assertTrue(str.contains("ENTER"));
        assertTrue(str.contains("Enter"));
        assertTrue(str.contains("13"));
    }

    // ── Helper ──────────────────────────────────────────────────────

    private static KeyEvent createKeyEvent(int keyCode) {
        return new KeyEvent(
                KeyEvent.KEYDOWN, "test", "#target", System.currentTimeMillis(),
                "", "", keyCode, false, false, false, false, false
        );
    }
}
