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
 * Tests for {@link EventType}.
 */
class EventTypeTest {

    @Test
    void constructor_withParent_setsSuperType() {
        EventType<Event> parent = new EventType<>("PARENT");
        EventType<Event> child = new EventType<>(parent, "CHILD");

        assertSame(parent, child.getSuperType());
    }

    @Test
    void constructor_rootType_superTypeIsNull() {
        EventType<Event> root = new EventType<>("ROOT");

        assertNull(root.getSuperType());
    }

    @Test
    void getName_returnsName() {
        EventType<Event> type = new EventType<>("MY_EVENT");

        assertEquals("MY_EVENT", type.getName());
    }

    @Test
    void toString_containsName() {
        EventType<Event> type = new EventType<>("SOME_TYPE");

        assertTrue(type.toString().contains("SOME_TYPE"));
    }

    @Test
    void hierarchy_mouseClickIsChildOfMouseAny() {
        assertSame(MouseEvent.ANY, MouseEvent.CLICK.getSuperType());
    }

    @Test
    void hierarchy_mouseAnyIsChildOfDomAny() {
        assertSame(DomEvent.ANY, MouseEvent.ANY.getSuperType());
    }

    @Test
    void hierarchy_domAnyIsChildOfRoot() {
        assertSame(Event.ROOT, DomEvent.ANY.getSuperType());
    }
}
