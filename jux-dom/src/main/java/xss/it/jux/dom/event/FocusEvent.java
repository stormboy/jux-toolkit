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
 * Represents a focus-related DOM event, fired when an element gains or
 * loses focus.
 *
 * <p>{@link #FOCUS} and {@link #BLUR} do not bubble, while
 * {@link #FOCUSIN} and {@link #FOCUSOUT} do. The
 * {@link #getRelatedTargetSelector() relatedTargetSelector} identifies the
 * element that is losing or gaining focus as a counterpart to the target.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class FocusEvent extends DomEvent {

    /**
     * The common super-type for all focus events.
     */
    public static final EventType<FocusEvent> ANY = new EventType<>(DomEvent.ANY, "FOCUS_EVENT");

    /**
     * Event type for focus events (does not bubble).
     */
    public static final EventType<FocusEvent> FOCUS = new EventType<>(ANY, "FOCUS");

    /**
     * Event type for blur events (does not bubble).
     */
    public static final EventType<FocusEvent> BLUR = new EventType<>(ANY, "BLUR");

    /**
     * Event type for focusin events (bubbles).
     */
    public static final EventType<FocusEvent> FOCUSIN = new EventType<>(ANY, "FOCUSIN");

    /**
     * Event type for focusout events (bubbles).
     */
    public static final EventType<FocusEvent> FOCUSOUT = new EventType<>(ANY, "FOCUSOUT");

    /**
     * A CSS selector identifying the related target element (the element
     * losing or gaining focus as the counterpart), or {@code null} if
     * there is no related target.
     */
    private final String relatedTargetSelector;

    /**
     * Creates a new focus event with all fields specified.
     *
     * @param eventType             the specific focus event type; must not be {@code null}
     * @param source                the object that originated this event; must not be {@code null}
     * @param targetSelector        the CSS selector identifying the target element
     * @param timestamp             the time in milliseconds since epoch when the event occurred
     * @param relatedTargetSelector the CSS selector identifying the related target, or {@code null}
     */
    public FocusEvent(EventType<FocusEvent> eventType, Object source,
                      String targetSelector, long timestamp,
                      String relatedTargetSelector) {
        super(eventType, source, targetSelector, timestamp);
        this.relatedTargetSelector = relatedTargetSelector;
    }

    /**
     * Returns the CSS selector identifying the related target element.
     *
     * <p>For {@link #FOCUS} and {@link #FOCUSIN} events, this is the element
     * that lost focus. For {@link #BLUR} and {@link #FOCUSOUT} events, this
     * is the element that gained focus.</p>
     *
     * @return the related target selector, or {@code null} if there is no related target
     */
    public String getRelatedTargetSelector() {
        return relatedTargetSelector;
    }
}
