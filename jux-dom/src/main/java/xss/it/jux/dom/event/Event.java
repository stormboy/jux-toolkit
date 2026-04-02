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

/**
 * Abstract base class for all events in the jux event system.
 *
 * <p>Every event carries an {@link EventType} that identifies it within the
 * type hierarchy, and a {@code source} object that originated the event.
 * An event can be {@linkplain #consume() consumed} to prevent further
 * propagation to subsequent handlers.</p>
 *
 * <p>The static {@link #ROOT} type sits at the top of the event-type
 * hierarchy; all other event types descend from it.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public abstract class Event {

    /**
     * The root event type. Every event type in the system is a descendant
     * of this type.
     */
    public static final EventType<Event> ROOT = new EventType<>("EVENT");

    /**
     * The specific type of this event within the event-type hierarchy.
     */
    private final EventType<? extends Event> eventType;

    /**
     * The object that originated this event.
     */
    private final Object source;

    /**
     * Whether this event has been consumed, preventing further propagation.
     */
    private boolean consumed;

    /**
     * Creates a new event with the given type and source.
     *
     * @param eventType the type of this event; must not be {@code null}
     * @param source    the object that originated this event; must not be {@code null}
     */
    protected Event(EventType<? extends Event> eventType, Object source) {
        if (eventType == null) {
            throw new IllegalArgumentException("eventType must not be null");
        }
        if (source == null) {
            throw new IllegalArgumentException("source must not be null");
        }
        this.eventType = eventType;
        this.source = source;
        this.consumed = false;
    }

    /**
     * Returns the type of this event.
     *
     * @return the event type
     */
    public EventType<? extends Event> getEventType() {
        return eventType;
    }

    /**
     * Returns the object that originated this event.
     *
     * @return the event source
     */
    public Object getSource() {
        return source;
    }

    /**
     * Marks this event as consumed. Once consumed, the event should not be
     * dispatched to any further handlers.
     */
    public void consume() {
        this.consumed = true;
    }

    /**
     * Returns whether this event has been consumed.
     *
     * @return {@code true} if the event has been consumed; {@code false} otherwise
     */
    public boolean isConsumed() {
        return consumed;
    }
}
