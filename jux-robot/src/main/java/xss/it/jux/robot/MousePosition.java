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
 * Represents the position of the mouse cursor on the screen.
 *
 * <p>Coordinates are in logical (unscaled) screen pixels using the virtual
 * desktop coordinate system. On multi-monitor setups, coordinates may be
 * negative (monitors to the left or above the primary).</p>
 *
 * @param x the horizontal position in logical pixels
 * @param y the vertical position in logical pixels
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
public record MousePosition(int x, int y) {

    @Override
    public String toString() {
        return "MousePosition[x=" + x + ", y=" + y + "]";
    }
}
