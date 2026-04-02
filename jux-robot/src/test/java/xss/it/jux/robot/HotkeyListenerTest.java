/*
 * Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
 */

package xss.it.jux.robot;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link HotkeyListener} functional interface.
 */
class HotkeyListenerTest {

    @Test
    void interface_isFunctionalInterface() {
        assertTrue(HotkeyListener.class.isAnnotationPresent(FunctionalInterface.class),
                "HotkeyListener must be annotated with @FunctionalInterface");
    }

    @Test
    void interface_isPublic() {
        assertTrue(java.lang.reflect.Modifier.isPublic(HotkeyListener.class.getModifiers()),
                "HotkeyListener must be public");
    }

    @Test
    void interface_isAnInterface() {
        assertTrue(HotkeyListener.class.isInterface(),
                "HotkeyListener must be an interface");
    }

    @Test
    void lambda_canBeAssigned() {
        AtomicBoolean fired = new AtomicBoolean(false);
        HotkeyListener listener = () -> fired.set(true);
        assertNotNull(listener);

        listener.onHotkeyPressed();
        assertTrue(fired.get(), "Lambda listener should have fired");
    }

    @Test
    void methodReference_canBeAssigned() {
        HotkeyListener listener = HotkeyListenerTest::noOp;
        assertNotNull(listener);
        // Should not throw
        listener.onHotkeyPressed();
    }

    @Test
    void onHotkeyPressed_hasSingleAbstractMethod() throws NoSuchMethodException {
        var method = HotkeyListener.class.getDeclaredMethod("onHotkeyPressed");
        assertNotNull(method);
        assertEquals(void.class, method.getReturnType());
        assertEquals(0, method.getParameterCount());
    }

    /** No-op method for method reference tests. */
    private static void noOp() {
        // intentionally empty
    }
}
