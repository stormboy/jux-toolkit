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
 * Tests for {@link Event}.
 */
class EventTest {

    /**
     * Concrete subclass of Event for testing purposes.
     */
    private static class TestEvent extends Event {
        TestEvent(EventType<? extends Event> eventType, Object source) {
            super(eventType, source);
        }
    }

    @Test
    void consume_marksConsumed() {
        Event event = new TestEvent(Event.ROOT, "source");

        event.consume();

        assertTrue(event.isConsumed());
    }

    @Test
    void isConsumed_fresh_returnsFalse() {
        Event event = new TestEvent(Event.ROOT, "source");

        assertFalse(event.isConsumed());
    }

    @Test
    void getEventType_returnsType() {
        Event event = new TestEvent(Event.ROOT, "source");

        assertSame(Event.ROOT, event.getEventType());
    }

    @Test
    void getSource_returnsSource() {
        Object source = new Object();
        Event event = new TestEvent(Event.ROOT, source);

        assertSame(source, event.getSource());
    }
}
