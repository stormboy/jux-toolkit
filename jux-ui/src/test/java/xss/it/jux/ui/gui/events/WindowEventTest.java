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

package xss.it.jux.ui.gui.events;

import org.junit.jupiter.api.Test;
import xss.it.jux.dom.event.EventType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for {@link WindowEvent}.
 *
 * <p>Verifies the event type hierarchy, constructor defaults,
 * main-frame flag, and all defined event type constants.</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
class WindowEventTest {

    @Test
    void eventType_any_isRoot() {
        // ANY is a root EventType with no parent (its super type is null)
        assertNull(WindowEvent.ANY.getSuperType(),
                "ANY should be a root event type with no parent");
        assertEquals("WINDOW", WindowEvent.ANY.getName());
    }

    @Test
    void eventType_closeRequest_parentIsAny() {
        assertSame(WindowEvent.ANY, WindowEvent.CLOSE_REQUEST.getSuperType(),
                "CLOSE_REQUEST should be a child of ANY");
        assertEquals("CLOSE_REQUEST", WindowEvent.CLOSE_REQUEST.getName());
    }

    @Test
    void constructor_default_mainFrameIsTrue() {
        WindowEvent event = new WindowEvent(WindowEvent.ANY);
        assertTrue(event.isMainFrame(),
                "Default constructor should set mainFrame to true");
    }

    @Test
    void isMainFrame_defaultConstructor_returnsTrue() {
        WindowEvent event = new WindowEvent(WindowEvent.CLOSE_REQUEST);
        assertTrue(event.isMainFrame());
    }

    @Test
    void getEventType_returnsCorrectType() {
        WindowEvent event = new WindowEvent(WindowEvent.RESIZED);
        assertSame(WindowEvent.RESIZED, event.getEventType(),
                "getEventType() should return the type passed to constructor");
    }

    @Test
    void toString_containsEventTypeName() {
        WindowEvent event = new WindowEvent(WindowEvent.FOCUSED);
        String str = event.toString();
        assertTrue(str.contains("FOCUSED"),
                "toString() should contain the event type name, got: " + str);
    }

    @Test
    void eventType_resized_exists() {
        assertNotNull(WindowEvent.RESIZED);
        assertEquals("RESIZED", WindowEvent.RESIZED.getName());
        assertSame(WindowEvent.ANY, WindowEvent.RESIZED.getSuperType());
    }

    @Test
    void eventType_focused_exists() {
        assertNotNull(WindowEvent.FOCUSED);
        assertEquals("FOCUSED", WindowEvent.FOCUSED.getName());
        assertSame(WindowEvent.ANY, WindowEvent.FOCUSED.getSuperType());
    }

    @Test
    void eventType_unfocused_exists() {
        assertNotNull(WindowEvent.UNFOCUSED);
        assertEquals("UNFOCUSED", WindowEvent.UNFOCUSED.getName());
        assertSame(WindowEvent.ANY, WindowEvent.UNFOCUSED.getSuperType());
    }

    @Test
    void eventType_moved_exists() {
        assertNotNull(WindowEvent.MOVED);
        assertEquals("MOVED", WindowEvent.MOVED.getName());
        assertSame(WindowEvent.ANY, WindowEvent.MOVED.getSuperType());
    }

    @Test
    void eventType_maximized_exists() {
        assertNotNull(WindowEvent.MAXIMIZED);
        assertEquals("MAXIMIZED", WindowEvent.MAXIMIZED.getName());
        assertSame(WindowEvent.ANY, WindowEvent.MAXIMIZED.getSuperType());
    }

    @Test
    void eventType_minimized_exists() {
        assertNotNull(WindowEvent.MINIMIZED);
        assertEquals("MINIMIZED", WindowEvent.MINIMIZED.getName());
        assertSame(WindowEvent.ANY, WindowEvent.MINIMIZED.getSuperType());
    }

    @Test
    void eventType_restored_exists() {
        assertNotNull(WindowEvent.RESTORED);
        assertEquals("RESTORED", WindowEvent.RESTORED.getName());
        assertSame(WindowEvent.ANY, WindowEvent.RESTORED.getSuperType());
    }

    @Test
    void eventType_fullscreen_exists() {
        assertNotNull(WindowEvent.FULLSCREEN);
        assertEquals("FULLSCREEN", WindowEvent.FULLSCREEN.getName());
        assertSame(WindowEvent.ANY, WindowEvent.FULLSCREEN.getSuperType());
    }

    @Test
    void eventType_documentReady_exists() {
        assertNotNull(WindowEvent.DOCUMENT_READY);
        assertEquals("DOCUMENT_READY", WindowEvent.DOCUMENT_READY.getName());
        assertSame(WindowEvent.ANY, WindowEvent.DOCUMENT_READY.getSuperType());
    }

    @Test
    void consume_marksEventAsConsumed() {
        WindowEvent event = new WindowEvent(WindowEvent.CLOSE_REQUEST);
        assertFalse(event.isConsumed(), "Event should not be consumed initially");

        event.consume();

        assertTrue(event.isConsumed(), "Event should be consumed after consume()");
    }

    @Test
    void getSource_returnsWindowEventClass() {
        WindowEvent event = new WindowEvent(WindowEvent.ANY);
        assertEquals(WindowEvent.class, event.getSource(),
                "Source should be WindowEvent.class as set in the constructor");
    }

    @Test
    void allEventTypes_areChildrenOfAny() {
        var types = List.of(
                WindowEvent.CLOSE_REQUEST,
                WindowEvent.RESIZED,
                WindowEvent.FOCUSED,
                WindowEvent.UNFOCUSED,
                WindowEvent.MOVED,
                WindowEvent.MAXIMIZED,
                WindowEvent.MINIMIZED,
                WindowEvent.RESTORED,
                WindowEvent.FULLSCREEN,
                WindowEvent.DOCUMENT_READY
        );

        for (var type : types) {
            assertSame(WindowEvent.ANY, type.getSuperType(),
                    type.getName() + " should be a child of ANY");
        }
    }
}
