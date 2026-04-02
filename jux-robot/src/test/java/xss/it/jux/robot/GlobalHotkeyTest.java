/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link GlobalHotkey} class.
 *
 * <p>These tests verify input validation and class structure only — no native
 * library is loaded. Tests that require actual hotkey registration should be
 * run as integration tests with the native library present.</p>
 */
class GlobalHotkeyTest {

    @Test
    void class_isFinal() {
        assertTrue(java.lang.reflect.Modifier.isFinal(GlobalHotkey.class.getModifiers()),
                "GlobalHotkey must be final");
    }

    @Test
    void class_isPublic() {
        assertTrue(java.lang.reflect.Modifier.isPublic(GlobalHotkey.class.getModifiers()),
                "GlobalHotkey must be public");
    }

    @Test
    void class_implementsAutoCloseable() {
        assertTrue(AutoCloseable.class.isAssignableFrom(GlobalHotkey.class),
                "GlobalHotkey must implement AutoCloseable");
    }

    @Test
    void register_nullKey_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> GlobalHotkey.register(null, () -> {}, Modifier.ALT));
    }

    @Test
    void register_nullListener_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> GlobalHotkey.register(KeyCode.X, null, Modifier.ALT));
    }

    @Test
    void register_nullModifiers_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> GlobalHotkey.register(KeyCode.X, () -> {}, (Modifier[]) null));
    }

    @Test
    void shutdownAll_whenNotInitialized_doesNotThrow() {
        // shutdownAll should be safe to call even if never initialized
        assertDoesNotThrow(GlobalHotkey::shutdownAll);
    }
}
