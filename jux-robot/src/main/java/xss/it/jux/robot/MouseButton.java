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

package xss.it.jux.robot;

/**
 * Identifies a mouse button for use with {@link Robot} mouse operations.
 *
 * <p>The {@link #nativeCode()} value is passed directly to the native Rust layer
 * where it maps to platform-specific button identifiers.</p>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
public enum MouseButton {

    /** The primary (left) mouse button. */
    LEFT(0),

    /** The secondary (right) mouse button. */
    RIGHT(1),

    /** The middle mouse button (scroll wheel click). */
    MIDDLE(2);

    /** The native code sent to the Rust FFI layer. */
    private final int nativeCode;

    /**
     * Creates a mouse button with the given native code.
     *
     * @param nativeCode the native code for this button
     */
    MouseButton(int nativeCode) {
        this.nativeCode = nativeCode;
    }

    /**
     * Returns the native code for this mouse button.
     *
     * @return the native code (0 = left, 1 = right, 2 = middle)
     */
    public int nativeCode() {
        return nativeCode;
    }
}
