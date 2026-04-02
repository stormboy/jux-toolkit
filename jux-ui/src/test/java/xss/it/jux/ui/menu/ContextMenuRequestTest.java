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

package xss.it.jux.ui.menu;

import org.junit.jupiter.api.Test;
import xss.it.jux.dom.DomRect;
import xss.it.jux.ui.gui.Window;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link ContextMenuRequest}.
 *
 * <p>Verifies the compact constructor's null checks, defensive copy of
 * the data map, and correct storage of all record components.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class ContextMenuRequestTest {

    /**
     * A minimal Window subclass for testing purposes.
     * Uses the protected no-arg constructor to avoid native initialization.
     */
    private static class StubWindow extends Window {
        StubWindow() {
            super();
        }
    }

    /** Creates a stub Window for testing (avoids native initialization). */
    private Window stubWindow() {
        return new StubWindow();
    }

    @Test
    void constructor_validArgs_storesAll() {
        DomRect bounds = new DomRect(10, 20, 100, 50, 20, 110, 70, 10);
        Map<String, String> data = Map.of("action", "copy");
        Window window = stubWindow();

        ContextMenuRequest request = new ContextMenuRequest(
                150.0, 200.0, bounds, "my-element", "div", data, window
        );

        assertEquals(150.0, request.cursorX());
        assertEquals(200.0, request.cursorY());
        assertEquals(bounds, request.elementBounds());
        assertEquals("my-element", request.elementId());
        assertEquals("div", request.elementType());
        assertEquals("copy", request.data().get("action"));
        assertSame(window, request.window());
    }

    @Test
    void constructor_nullElementBounds_throwsNPE() {
        Window window = stubWindow();
        assertThrows(NullPointerException.class,
                () -> new ContextMenuRequest(0, 0, null, "id", "div", Map.of(), window),
                "null elementBounds should throw NullPointerException");
    }

    @Test
    void constructor_nullElementId_throwsNPE() {
        Window window = stubWindow();
        assertThrows(NullPointerException.class,
                () -> new ContextMenuRequest(0, 0, DomRect.ZERO, null, "div", Map.of(), window),
                "null elementId should throw NullPointerException");
    }

    @Test
    void constructor_nullElementType_throwsNPE() {
        Window window = stubWindow();
        assertThrows(NullPointerException.class,
                () -> new ContextMenuRequest(0, 0, DomRect.ZERO, "id", null, Map.of(), window),
                "null elementType should throw NullPointerException");
    }

    @Test
    void constructor_nullData_throwsNPE() {
        Window window = stubWindow();
        assertThrows(NullPointerException.class,
                () -> new ContextMenuRequest(0, 0, DomRect.ZERO, "id", "div", null, window),
                "null data should throw NullPointerException");
    }

    @Test
    void constructor_nullWindow_throwsNPE() {
        assertThrows(NullPointerException.class,
                () -> new ContextMenuRequest(0, 0, DomRect.ZERO, "id", "div", Map.of(), null),
                "null window should throw NullPointerException");
    }

    @Test
    void data_isDefensivelyCopied() {
        Window window = stubWindow();
        HashMap<String, String> mutableData = new HashMap<>();
        mutableData.put("key", "value");

        ContextMenuRequest request = new ContextMenuRequest(
                0, 0, DomRect.ZERO, "id", "div", mutableData, window
        );

        // Mutate the original map
        mutableData.put("new-key", "new-value");

        // The request's data should not reflect the mutation
        assertFalse(request.data().containsKey("new-key"),
                "Data map should be defensively copied; external mutation should not be visible");
        assertEquals(1, request.data().size());
    }

    @Test
    void data_isUnmodifiable() {
        Window window = stubWindow();
        ContextMenuRequest request = new ContextMenuRequest(
                0, 0, DomRect.ZERO, "id", "div", Map.of("k", "v"), window
        );

        assertThrows(UnsupportedOperationException.class,
                () -> request.data().put("x", "y"),
                "Data map should be unmodifiable (Map.copyOf)");
    }

    @Test
    void constructor_emptyData_accepted() {
        Window window = stubWindow();
        ContextMenuRequest request = new ContextMenuRequest(
                0, 0, DomRect.ZERO, "", "span", Map.of(), window
        );

        assertTrue(request.data().isEmpty());
        assertEquals("", request.elementId());
    }
}
