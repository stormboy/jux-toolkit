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

import java.util.Objects;

/**
 * Modifier keys for global hotkey registration.
 *
 * <p>Each modifier carries a single bit in a bitmask that is sent to the native
 * layer. Multiple modifiers are combined via {@link #toBitmask(Modifier...)}.</p>
 *
 * <h2>Example</h2>
 * <pre>{@code
 * // Ctrl+Shift bitmask = 3
 * int mask = Modifier.toBitmask(Modifier.CONTROL, Modifier.SHIFT);
 * }</pre>
 *
 * <p>The bitmask layout matches the Rust {@code map_modifiers()} function in
 * {@code c-abi/src/robot/hotkey.rs}.</p>
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 * @see GlobalHotkey
 */
public enum Modifier {

    /** Shift key (left or right). */
    SHIFT(1),

    /** Control key (left or right). */
    CONTROL(2),

    /** Alt key (Option on macOS). */
    ALT(4),

    /** Meta key (Windows key / Command on macOS). */
    META(8);

    /** The native bitmask bit for this modifier. */
    private final int nativeBit;

    /**
     * Creates a modifier with the given native bitmask bit.
     *
     * @param nativeBit the native bit value (power of two)
     */
    Modifier(int nativeBit) {
        this.nativeBit = nativeBit;
    }

    /**
     * Returns the native bitmask bit for this modifier.
     *
     * @return the bit value (1, 2, 4, or 8)
     */
    public int nativeBit() {
        return nativeBit;
    }

    /**
     * Combines multiple modifiers into a bitmask for the native layer.
     *
     * @param modifiers the modifiers to combine (may be empty)
     * @return the combined bitmask (0 if no modifiers)
     * @throws NullPointerException if {@code modifiers} is null
     */
    public static int toBitmask(Modifier... modifiers) {
        Objects.requireNonNull(modifiers, "modifiers");
        int mask = 0;
        for (Modifier m : modifiers) {
            mask |= m.nativeBit;
        }
        return mask;
    }
}
