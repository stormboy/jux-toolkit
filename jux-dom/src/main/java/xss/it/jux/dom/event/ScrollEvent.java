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
 * Represents a scroll-related DOM event, fired when an element or the
 * document is scrolled.
 *
 * <p>A {@code ScrollEvent} provides both document-level scroll coordinates
 * ({@link #getScrollX()}, {@link #getScrollY()}) and element-level scroll
 * offsets ({@link #getElementScrollTop()}, {@link #getElementScrollLeft()}).</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class ScrollEvent extends DomEvent {

    /**
     * The common super-type for all scroll events.
     */
    public static final EventType<ScrollEvent> ANY = new EventType<>(DomEvent.ANY, "SCROLL_EVENT");

    /**
     * Event type for scroll events.
     */
    public static final EventType<ScrollEvent> SCROLL = new EventType<>(ANY, "SCROLL");

    /**
     * The horizontal scroll position of the document or window.
     */
    private final double scrollX;

    /**
     * The vertical scroll position of the document or window.
     */
    private final double scrollY;

    /**
     * The number of pixels the element's content is scrolled from its top edge.
     */
    private final double elementScrollTop;

    /**
     * The number of pixels the element's content is scrolled from its left edge.
     */
    private final double elementScrollLeft;

    /**
     * Creates a new scroll event with all fields specified.
     *
     * @param eventType         the specific scroll event type; must not be {@code null}
     * @param source            the object that originated this event; must not be {@code null}
     * @param targetSelector    the CSS selector identifying the target element
     * @param timestamp         the time in milliseconds since epoch when the event occurred
     * @param scrollX           the horizontal scroll position of the document
     * @param scrollY           the vertical scroll position of the document
     * @param elementScrollTop  the vertical scroll offset of the element
     * @param elementScrollLeft the horizontal scroll offset of the element
     */
    public ScrollEvent(EventType<ScrollEvent> eventType, Object source,
                       String targetSelector, long timestamp,
                       double scrollX, double scrollY,
                       double elementScrollTop, double elementScrollLeft) {
        super(eventType, source, targetSelector, timestamp);
        this.scrollX = scrollX;
        this.scrollY = scrollY;
        this.elementScrollTop = elementScrollTop;
        this.elementScrollLeft = elementScrollLeft;
    }

    /**
     * Returns the horizontal scroll position of the document or window.
     *
     * @return the horizontal scroll position in pixels
     */
    public double getScrollX() {
        return scrollX;
    }

    /**
     * Returns the vertical scroll position of the document or window.
     *
     * @return the vertical scroll position in pixels
     */
    public double getScrollY() {
        return scrollY;
    }

    /**
     * Returns the number of pixels the element's content is scrolled
     * from its top edge.
     *
     * @return the element's vertical scroll offset
     */
    public double getElementScrollTop() {
        return elementScrollTop;
    }

    /**
     * Returns the number of pixels the element's content is scrolled
     * from its left edge.
     *
     * @return the element's horizontal scroll offset
     */
    public double getElementScrollLeft() {
        return elementScrollLeft;
    }
}
