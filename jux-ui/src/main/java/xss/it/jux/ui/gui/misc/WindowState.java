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

package xss.it.jux.ui.gui.misc;

/**
 * Represents the visual state of a window.
 *
 * <p>This enum is used as the value type for the window's
 * {@code windowStateProperty()}, providing a single observable that
 * captures all possible window states. Changing the property value
 * drives the native window to the corresponding state; native state
 * changes (e.g., user clicks maximize) update the property and fire
 * change listeners.</p>
 *
 * <p>Usage:</p>
 * <pre>{@code
 * // Listen for state changes
 * window.windowStateProperty().addListener((obs, oldState, newState) -> {
 *     System.out.println("State: " + oldState + " -> " + newState);
 * });
 *
 * // Programmatically change state
 * window.setWindowState(WindowState.MAXIMIZED);
 * window.setWindowState(WindowState.NORMAL);
 * }</pre>
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public enum WindowState {

    /** Normal (restored) window — not maximized, minimized, or fullscreen. */
    NORMAL,

    /** Window is maximized — fills the work area (excluding taskbar). */
    MAXIMIZED,

    /** Window is minimized (iconified) — collapsed to the taskbar. */
    ICONIFIED,

    /** Window is in fullscreen mode — covers the entire screen. */
    FULL_SCREEN
}
