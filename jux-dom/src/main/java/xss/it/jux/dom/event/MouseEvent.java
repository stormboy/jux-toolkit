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
 * Represents a mouse-related DOM event such as clicks, movement, and
 * context-menu activation.
 *
 * <p>Each {@code MouseEvent} carries the pointer coordinates in multiple
 * coordinate systems (client, offset, page), the mouse button(s) involved,
 * and modifier-key state at the time of the event.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public class MouseEvent extends DomEvent {

    /**
     * The common super-type for all mouse events.
     */
    public static final EventType<MouseEvent> ANY = new EventType<>(DomEvent.ANY, "MOUSE");

    /**
     * Event type for mouse click events.
     */
    public static final EventType<MouseEvent> CLICK = new EventType<>(ANY, "CLICK");

    /**
     * Event type for mouse double-click events.
     */
    public static final EventType<MouseEvent> DBLCLICK = new EventType<>(ANY, "DBLCLICK");

    /**
     * Event type for mouse button press events.
     */
    public static final EventType<MouseEvent> MOUSEDOWN = new EventType<>(ANY, "MOUSEDOWN");

    /**
     * Event type for mouse button release events.
     */
    public static final EventType<MouseEvent> MOUSEUP = new EventType<>(ANY, "MOUSEUP");

    /**
     * Event type for mouse movement events.
     */
    public static final EventType<MouseEvent> MOUSEMOVE = new EventType<>(ANY, "MOUSEMOVE");

    /**
     * Event type for mouse enter events (does not bubble).
     */
    public static final EventType<MouseEvent> MOUSEENTER = new EventType<>(ANY, "MOUSEENTER");

    /**
     * Event type for mouse leave events (does not bubble).
     */
    public static final EventType<MouseEvent> MOUSELEAVE = new EventType<>(ANY, "MOUSELEAVE");

    /**
     * Event type for context-menu (right-click) events.
     */
    public static final EventType<MouseEvent> CONTEXTMENU = new EventType<>(ANY, "CONTEXTMENU");

    /**
     * The horizontal coordinate relative to the viewport.
     */
    private final double clientX;

    /**
     * The vertical coordinate relative to the viewport.
     */
    private final double clientY;

    /**
     * The horizontal coordinate relative to the target element.
     */
    private final double offsetX;

    /**
     * The vertical coordinate relative to the target element.
     */
    private final double offsetY;

    /**
     * The horizontal coordinate relative to the entire document.
     */
    private final double pageX;

    /**
     * The vertical coordinate relative to the entire document.
     */
    private final double pageY;

    /**
     * The button number that was pressed (0 = primary, 1 = middle, 2 = secondary).
     */
    private final int button;

    /**
     * A bitmask indicating which buttons are currently pressed.
     */
    private final int buttons;

    /**
     * Whether the Ctrl key was held down when the event fired.
     */
    private final boolean ctrlKey;

    /**
     * Whether the Shift key was held down when the event fired.
     */
    private final boolean shiftKey;

    /**
     * Whether the Alt key was held down when the event fired.
     */
    private final boolean altKey;

    /**
     * Whether the Meta key (Cmd on macOS, Win on Windows) was held down
     * when the event fired.
     */
    private final boolean metaKey;

    /**
     * Creates a new mouse event with all fields specified.
     *
     * @param eventType      the specific mouse event type; must not be {@code null}
     * @param source         the object that originated this event; must not be {@code null}
     * @param targetSelector the CSS selector identifying the target element
     * @param timestamp      the time in milliseconds since epoch when the event occurred
     * @param clientX        the horizontal coordinate relative to the viewport
     * @param clientY        the vertical coordinate relative to the viewport
     * @param offsetX        the horizontal coordinate relative to the target element
     * @param offsetY        the vertical coordinate relative to the target element
     * @param pageX          the horizontal coordinate relative to the entire document
     * @param pageY          the vertical coordinate relative to the entire document
     * @param button         the button number that was pressed
     * @param buttons        a bitmask indicating which buttons are currently pressed
     * @param ctrlKey        whether the Ctrl key was held down
     * @param shiftKey       whether the Shift key was held down
     * @param altKey         whether the Alt key was held down
     * @param metaKey        whether the Meta key was held down
     */
    public MouseEvent(EventType<MouseEvent> eventType, Object source,
                      String targetSelector, long timestamp,
                      double clientX, double clientY,
                      double offsetX, double offsetY,
                      double pageX, double pageY,
                      int button, int buttons,
                      boolean ctrlKey, boolean shiftKey,
                      boolean altKey, boolean metaKey) {
        super(eventType, source, targetSelector, timestamp);
        this.clientX = clientX;
        this.clientY = clientY;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.pageX = pageX;
        this.pageY = pageY;
        this.button = button;
        this.buttons = buttons;
        this.ctrlKey = ctrlKey;
        this.shiftKey = shiftKey;
        this.altKey = altKey;
        this.metaKey = metaKey;
    }

    /**
     * Returns the horizontal coordinate relative to the viewport.
     *
     * @return the client X coordinate
     */
    public double getClientX() {
        return clientX;
    }

    /**
     * Returns the vertical coordinate relative to the viewport.
     *
     * @return the client Y coordinate
     */
    public double getClientY() {
        return clientY;
    }

    /**
     * Returns the horizontal coordinate relative to the target element.
     *
     * @return the offset X coordinate
     */
    public double getOffsetX() {
        return offsetX;
    }

    /**
     * Returns the vertical coordinate relative to the target element.
     *
     * @return the offset Y coordinate
     */
    public double getOffsetY() {
        return offsetY;
    }

    /**
     * Returns the horizontal coordinate relative to the entire document.
     *
     * @return the page X coordinate
     */
    public double getPageX() {
        return pageX;
    }

    /**
     * Returns the vertical coordinate relative to the entire document.
     *
     * @return the page Y coordinate
     */
    public double getPageY() {
        return pageY;
    }

    /**
     * Returns the button number that was pressed when the event fired.
     *
     * <p>Values: 0 = primary (left), 1 = middle (wheel), 2 = secondary (right).</p>
     *
     * @return the button number
     */
    public int getButton() {
        return button;
    }

    /**
     * Returns a bitmask indicating which buttons are currently pressed.
     *
     * <p>Bit 0 = primary, bit 1 = secondary, bit 2 = middle.</p>
     *
     * @return the buttons bitmask
     */
    public int getButtons() {
        return buttons;
    }

    /**
     * Returns whether the Ctrl key was held down when the event fired.
     *
     * @return {@code true} if Ctrl was pressed; {@code false} otherwise
     */
    public boolean isCtrlKey() {
        return ctrlKey;
    }

    /**
     * Returns whether the Shift key was held down when the event fired.
     *
     * @return {@code true} if Shift was pressed; {@code false} otherwise
     */
    public boolean isShiftKey() {
        return shiftKey;
    }

    /**
     * Returns whether the Alt key was held down when the event fired.
     *
     * @return {@code true} if Alt was pressed; {@code false} otherwise
     */
    public boolean isAltKey() {
        return altKey;
    }

    /**
     * Returns whether the Meta key was held down when the event fired.
     *
     * @return {@code true} if Meta was pressed; {@code false} otherwise
     */
    public boolean isMetaKey() {
        return metaKey;
    }
}
