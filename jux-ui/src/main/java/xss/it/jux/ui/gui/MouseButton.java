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

package xss.it.jux.ui.gui;

/**
 * Identifies a physical mouse button used in UI interactions.
 *
 * <p>This enum is used by tray icon events and other native UI events
 * to indicate which mouse button triggered the action. The wire codes
 * match the native C ABI convention (0 = left, 1 = right, 2 = middle).</p>
 *
 * @author XDSSWAR
 * Created on 03/28/2026
 * Project: jux-toolkit
 */
public enum MouseButton {

    /** The primary (left) mouse button. */
    LEFT(0),

    /** The secondary (right) mouse button. */
    RIGHT(1),

    /** The middle mouse button (scroll wheel click). */
    MIDDLE(2);

    /** The native wire code sent by the C ABI. */
    private final int code;

    MouseButton(int code) {
        this.code = code;
    }

    /**
     * Returns the native wire code for this button.
     *
     * @return the C ABI button code (0 = left, 1 = right, 2 = middle)
     */
    public int code() {
        return code;
    }

    /**
     * Returns the {@code MouseButton} corresponding to the given native code.
     *
     * @param code the native wire code (0, 1, or 2)
     * @return the matching {@code MouseButton}, or {@link #LEFT} if unknown
     */
    public static MouseButton fromCode(int code) {
        return switch (code) {
            case 1 -> RIGHT;
            case 2 -> MIDDLE;
            default -> LEFT;
        };
    }
}
