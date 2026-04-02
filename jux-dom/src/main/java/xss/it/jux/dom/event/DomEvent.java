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
 * Base class for all DOM-related events.
 *
 * <p>A {@code DomEvent} extends {@link Event} with DOM-specific information:
 * a CSS selector identifying the target element, and a timestamp indicating
 * when the event occurred.</p>
 *
 * <p>All concrete DOM event classes (e.g., {@link MouseEvent}, {@link KeyEvent})
 * extend this class.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class DomEvent extends Event {

    /**
     * The common super-type for all DOM events.
     */
    public static final EventType<DomEvent> ANY = new EventType<>(Event.ROOT, "DOM");

    /**
     * A CSS selector identifying the target element of this event.
     */
    private final String targetSelector;

    /**
     * The timestamp (in milliseconds since epoch) when this event occurred.
     */
    private final long timestamp;

    /**
     * Creates a new DOM event.
     *
     * @param eventType      the specific event type; must not be {@code null}
     * @param source         the object that originated this event; must not be {@code null}
     * @param targetSelector the CSS selector identifying the target element
     * @param timestamp      the time in milliseconds since epoch when the event occurred
     */
    public DomEvent(EventType<? extends DomEvent> eventType, Object source,
                    String targetSelector, long timestamp) {
        super(eventType, source);
        this.targetSelector = targetSelector;
        this.timestamp = timestamp;
    }

    /**
     * Returns the CSS selector identifying the target element of this event.
     *
     * @return the target selector, or {@code null} if not available
     */
    public String getTargetSelector() {
        return targetSelector;
    }

    /**
     * Returns the timestamp when this event occurred.
     *
     * @return the time in milliseconds since epoch
     */
    public long getTimestamp() {
        return timestamp;
    }
}
