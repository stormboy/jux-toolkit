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

package xss.it.jux.dom;

/**
 * An immutable record representing the bounding rectangle of a DOM element,
 * equivalent to the browser's {@code DOMRect}.
 *
 * <p>Instances describe an element's position and dimensions relative to the
 * viewport. The {@link #ZERO} constant can be used as a safe default when
 * no rectangle information is available.</p>
 *
 * @param x      the x-coordinate of the rectangle's origin
 * @param y      the y-coordinate of the rectangle's origin
 * @param width  the width of the rectangle
 * @param height the height of the rectangle
 * @param top    the top edge coordinate
 * @param right  the right edge coordinate
 * @param bottom the bottom edge coordinate
 * @param left   the left edge coordinate
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public record DomRect(double x, double y, double width, double height,
                      double top, double right, double bottom, double left) {

    /**
     * A zero-sized rectangle at the origin, suitable as a default value.
     */
    public static final DomRect ZERO = new DomRect(0, 0, 0, 0, 0, 0, 0, 0);

    /**
     * Returns {@code true} if this rectangle has zero width and zero height.
     *
     * @return {@code true} if the rectangle is empty
     */
    public boolean isEmpty() {
        return width == 0 && height == 0;
    }

    /**
     * Tests whether the given point lies inside this rectangle.
     *
     * @param px the x-coordinate of the point
     * @param py the y-coordinate of the point
     * @return {@code true} if the point is within the rectangle's bounds
     */
    public boolean contains(double px, double py) {
        return px >= left && px <= right && py >= top && py <= bottom;
    }

    /**
     * Returns the horizontal center of this rectangle.
     *
     * @return the center x-coordinate
     */
    public double centerX() {
        return x + width / 2.0;
    }

    /**
     * Returns the vertical center of this rectangle.
     *
     * @return the center y-coordinate
     */
    public double centerY() {
        return y + height / 2.0;
    }
}
