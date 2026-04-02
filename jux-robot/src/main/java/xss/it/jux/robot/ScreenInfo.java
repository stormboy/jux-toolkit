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
 * Information about a connected display monitor.
 *
 * <p>Coordinates ({@code x}, {@code y}) represent the monitor's top-left
 * corner in the virtual desktop coordinate system. Dimensions ({@code width},
 * {@code height}) are in physical pixels.</p>
 *
 * @param index       the zero-based monitor index
 * @param x           horizontal position of the top-left corner
 * @param y           vertical position of the top-left corner
 * @param width       the monitor width in physical pixels
 * @param height      the monitor height in physical pixels
 * @param scaleFactor the DPI scale factor (e.g. 1.0, 1.25, 1.5, 2.0)
 * @param primary     {@code true} if this is the primary monitor
 *
 * @author XDSSWAR
 * Created on 04/02/2026
 * Project: jux-toolkit
 */
public record ScreenInfo(
        int index,
        int x,
        int y,
        int width,
        int height,
        double scaleFactor,
        boolean primary
) {

    @Override
    public String toString() {
        return "ScreenInfo[index=" + index
                + ", pos=(" + x + ", " + y + ")"
                + ", size=" + width + "x" + height
                + ", scale=" + scaleFactor
                + (primary ? ", primary" : "")
                + "]";
    }
}
