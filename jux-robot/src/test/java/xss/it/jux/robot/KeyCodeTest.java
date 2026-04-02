/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link KeyCode} enum.
 */
class KeyCodeTest {

    @Test
    void nativeCode_letterA_returnsOne() {
        assertEquals(1, KeyCode.A.nativeCode());
    }

    @Test
    void nativeCode_letterZ_returnsTwentySix() {
        assertEquals(26, KeyCode.Z.nativeCode());
    }

    @Test
    void nativeCode_digit0_returnsTwentySeven() {
        assertEquals(27, KeyCode.DIGIT_0.nativeCode());
    }

    @Test
    void nativeCode_f1_returnsThirtySeven() {
        assertEquals(37, KeyCode.F1.nativeCode());
    }

    @Test
    void nativeCode_enter_returnsEightyOne() {
        assertEquals(81, KeyCode.ENTER.nativeCode());
    }

    @Test
    void nativeCode_space_returnsEightyThree() {
        assertEquals(83, KeyCode.SPACE.nativeCode());
    }

    @Test
    void values_containsAllModifiers() {
        Set<KeyCode> modifiers = Set.of(
                KeyCode.SHIFT_LEFT, KeyCode.SHIFT_RIGHT,
                KeyCode.CONTROL_LEFT, KeyCode.CONTROL_RIGHT,
                KeyCode.ALT_LEFT, KeyCode.ALT_RIGHT,
                KeyCode.META_LEFT, KeyCode.META_RIGHT
        );
        Set<KeyCode> allKeys = Set.of(KeyCode.values());
        assertTrue(allKeys.containsAll(modifiers));
    }

    @Test
    void values_containsAllArrows() {
        Set<KeyCode> arrows = Set.of(KeyCode.UP, KeyCode.DOWN, KeyCode.LEFT, KeyCode.RIGHT);
        Set<KeyCode> allKeys = Set.of(KeyCode.values());
        assertTrue(allKeys.containsAll(arrows));
    }

    @Test
    void values_containsAllFunctionKeys() {
        for (int i = 1; i <= 24; i++) {
            assertNotNull(KeyCode.valueOf("F" + i), "Missing F" + i);
        }
    }

    @Test
    void values_containsNumpad() {
        for (int i = 0; i <= 9; i++) {
            assertNotNull(KeyCode.valueOf("NUMPAD_" + i), "Missing NUMPAD_" + i);
        }
        assertNotNull(KeyCode.NUMPAD_ADD);
        assertNotNull(KeyCode.NUMPAD_SUBTRACT);
        assertNotNull(KeyCode.NUMPAD_MULTIPLY);
        assertNotNull(KeyCode.NUMPAD_DIVIDE);
        assertNotNull(KeyCode.NUMPAD_DECIMAL);
        assertNotNull(KeyCode.NUMPAD_ENTER);
    }

    @Test
    void nativeCodes_areAllPositive() {
        for (KeyCode kc : KeyCode.values()) {
            assertTrue(kc.nativeCode() > 0,
                    kc.name() + " has non-positive native code: " + kc.nativeCode());
        }
    }

    @Test
    void nativeCodes_areUnique() {
        KeyCode[] values = KeyCode.values();
        Set<Integer> codes = Arrays.stream(values)
                .map(KeyCode::nativeCode)
                .collect(Collectors.toSet());
        assertEquals(values.length, codes.size(), "Duplicate native codes detected");
    }

    @Test
    void valueOf_validName_returnsKeyCode() {
        assertEquals(KeyCode.ESCAPE, KeyCode.valueOf("ESCAPE"));
        assertEquals(KeyCode.TAB, KeyCode.valueOf("TAB"));
    }

    @Test
    void valueOf_invalidName_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> KeyCode.valueOf("NOT_A_KEY"));
    }

    @Test
    void values_totalCount_atLeast100() {
        // We defined ~123 key codes
        assertTrue(KeyCode.values().length >= 100,
                "Expected at least 100 key codes, got " + KeyCode.values().length);
    }
}
