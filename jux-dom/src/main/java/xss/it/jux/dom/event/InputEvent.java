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
 * Represents an input-related DOM event, fired when the value of an
 * {@code <input>}, {@code <select>}, or {@code <textarea>} element changes.
 *
 * <p>The {@link #INPUT} type fires on every keystroke or programmatic change,
 * while {@link #CHANGE} fires when the element loses focus after its value
 * has been modified.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class InputEvent extends DomEvent {

    /**
     * The common super-type for all input events.
     */
    public static final EventType<InputEvent> ANY = new EventType<>(DomEvent.ANY, "INPUT_EVENT");

    /**
     * Event type for input events, fired on every value change.
     */
    public static final EventType<InputEvent> INPUT = new EventType<>(ANY, "INPUT");

    /**
     * Event type for change events, fired when the element loses focus
     * after its value has been modified.
     */
    public static final EventType<InputEvent> CHANGE = new EventType<>(ANY, "CHANGE");

    /**
     * The current value of the input element at the time of the event.
     */
    private final String value;

    /**
     * Creates a new input event with all fields specified.
     *
     * @param eventType      the specific input event type; must not be {@code null}
     * @param source         the object that originated this event; must not be {@code null}
     * @param targetSelector the CSS selector identifying the target element
     * @param timestamp      the time in milliseconds since epoch when the event occurred
     * @param value          the current value of the input element
     */
    public InputEvent(EventType<InputEvent> eventType, Object source,
                      String targetSelector, long timestamp,
                      String value) {
        super(eventType, source, targetSelector, timestamp);
        this.value = value;
    }

    /**
     * Returns the current value of the input element at the time of the event.
     *
     * @return the input value, or {@code null} if not available
     */
    public String getValue() {
        return value;
    }
}
