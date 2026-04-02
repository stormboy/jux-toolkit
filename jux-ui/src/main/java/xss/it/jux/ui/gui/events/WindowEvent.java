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

import xss.it.jux.dom.event.EventType;
import xss.it.jux.dom.event.Event;
import xss.it.jux.ui.gui.Window;
import xss.it.jux.ui.gui.WindowEventHandler;

/**
 * An event that occurs on a {@link Window}. Window events include
 * close requests, resize, focus, move, maximize, and minimize.
 *
 * <p>Event types form a hierarchy rooted at {@link #ANY}. Register
 * handlers via {@link Window#addEventHandler(EventType, WindowEventHandler)}.</p>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public final class WindowEvent extends Event {

    /** Root event type for all window events. */
    public static final EventType<WindowEvent> ANY =
            new EventType<>("WINDOW");

    /** Fired when the user or system requests the window to close. */
    public static final EventType<WindowEvent> CLOSE_REQUEST =
            new EventType<>(ANY, "CLOSE_REQUEST");

    /** Fired after the window has been resized. */
    public static final EventType<WindowEvent> RESIZED =
            new EventType<>(ANY, "RESIZED");

    /** Fired when the window gains focus. */
    public static final EventType<WindowEvent> FOCUSED =
            new EventType<>(ANY, "FOCUSED");

    /** Fired when the window loses focus. */
    public static final EventType<WindowEvent> UNFOCUSED =
            new EventType<>(ANY, "UNFOCUSED");

    /** Fired after the window has been moved. */
    public static final EventType<WindowEvent> MOVED =
            new EventType<>(ANY, "MOVED");

    /** Fired when the window is maximized. */
    public static final EventType<WindowEvent> MAXIMIZED =
            new EventType<>(ANY, "MAXIMIZED");

    /** Fired when the window is minimized. */
    public static final EventType<WindowEvent> MINIMIZED =
            new EventType<>(ANY, "MINIMIZED");

    /** Fired when the window is restored from maximized or minimized state. */
    public static final EventType<WindowEvent> RESTORED =
            new EventType<>(ANY, "RESTORED");

    /** Fired when the window enters fullscreen mode. */
    public static final EventType<WindowEvent> FULLSCREEN =
            new EventType<>(ANY, "FULLSCREEN");

    /** Fired before the window becomes visible. Consuming this event cancels the show. */
    public static final EventType<WindowEvent> WINDOW_SHOWING =
            new EventType<>(ANY, "WINDOW_SHOWING");

    /** Fired after the window has become visible. */
    public static final EventType<WindowEvent> WINDOW_SHOWN =
            new EventType<>(ANY, "WINDOW_SHOWN");

    /** Fired before the window is hidden. Consuming this event cancels the hide. */
    public static final EventType<WindowEvent> WINDOW_HIDING =
            new EventType<>(ANY, "WINDOW_HIDING");

    /** Fired after the window has been hidden. */
    public static final EventType<WindowEvent> WINDOW_HIDDEN =
            new EventType<>(ANY, "WINDOW_HIDDEN");

    /** Fired when the webview content has finished loading and the DOM is ready. */
    public static final EventType<WindowEvent> DOCUMENT_READY =
            new EventType<>(ANY, "DOCUMENT_READY");

    /**
     * Whether this event relates to the main (top-level) frame.
     * For {@link #DOCUMENT_READY}, {@code true} means the top-level page
     * finished loading (not an iframe or sub-resource).
     */
    private final boolean mainFrame;

    /**
     * Creates a new window event with the given type.
     *
     * @param eventType the event type
     */
    public WindowEvent(EventType<WindowEvent> eventType) {
        this(eventType, true);
    }

    /**
     * Creates a new window event with the given type and main-frame flag.
     * Package-private — only the framework creates events with explicit main-frame state.
     *
     * @param eventType the event type
     * @param mainFrame {@code true} if this event relates to the top-level frame
     */
    WindowEvent(EventType<WindowEvent> eventType, boolean mainFrame) {
        super(eventType, WindowEvent.class);
        this.mainFrame = mainFrame;
    }

    /**
     * Returns whether this event relates to the main (top-level) frame.
     * Useful for {@link #DOCUMENT_READY} to distinguish the top-level page
     * load from iframe loads.
     *
     * @return {@code true} if this is a main-frame event
     */
    public boolean isMainFrame() {
        return mainFrame;
    }

    @Override
    public String toString() {
        return "WindowEvent[" + getEventType().getName() + "]";
    }
}
