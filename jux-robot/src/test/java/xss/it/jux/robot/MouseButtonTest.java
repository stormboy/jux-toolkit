/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 *
 * This file is part of Jux Toolkit.
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link MouseButton} enum.
 */
class MouseButtonTest {

    @Test
    void nativeCode_left_returnsZero() {
        assertEquals(0, MouseButton.LEFT.nativeCode());
    }

    @Test
    void nativeCode_right_returnsOne() {
        assertEquals(1, MouseButton.RIGHT.nativeCode());
    }

    @Test
    void nativeCode_middle_returnsTwo() {
        assertEquals(2, MouseButton.MIDDLE.nativeCode());
    }

    @Test
    void values_threeButtons_allPresent() {
        MouseButton[] values = MouseButton.values();
        assertEquals(3, values.length);
        assertArrayEquals(
                new MouseButton[]{MouseButton.LEFT, MouseButton.RIGHT, MouseButton.MIDDLE},
                values
        );
    }

    @Test
    void valueOf_validName_returnsButton() {
        assertEquals(MouseButton.LEFT, MouseButton.valueOf("LEFT"));
        assertEquals(MouseButton.RIGHT, MouseButton.valueOf("RIGHT"));
        assertEquals(MouseButton.MIDDLE, MouseButton.valueOf("MIDDLE"));
    }

    @Test
    void valueOf_invalidName_throwsIAE() {
        assertThrows(IllegalArgumentException.class, () -> MouseButton.valueOf("INVALID"));
    }

    @Test
    void nativeCodes_areUnique() {
        MouseButton[] values = MouseButton.values();
        long distinctCodes = java.util.Arrays.stream(values)
                .mapToInt(MouseButton::nativeCode)
                .distinct()
                .count();
        assertEquals(values.length, distinctCodes);
    }
}
