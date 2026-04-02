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
 * Typed interface for HTML {@code <canvas>} elements, providing access to
 * canvas-specific properties such as the drawing surface dimensions and
 * data URL export.
 *
 * @author XDSSWAR
 * Created on 03/25/2026
 * Project: jux-toolkit
 */
public interface Canvas extends Element {

    /**
     * Returns the width of the canvas drawing surface in pixels.
     *
     * @return the canvas width
     */
    int getCanvasWidth();

    /**
     * Sets the width of the canvas drawing surface in pixels.
     *
     * @param width the width in pixels
     * @return this element for fluent chaining
     */
    Canvas setCanvasWidth(int width);

    /**
     * Returns the height of the canvas drawing surface in pixels.
     *
     * @return the canvas height
     */
    int getCanvasHeight();

    /**
     * Sets the height of the canvas drawing surface in pixels.
     *
     * @param height the height in pixels
     * @return this element for fluent chaining
     */
    Canvas setCanvasHeight(int height);

    /**
     * Exports the canvas content as a data URL in the specified image format.
     *
     * @param type the MIME type of the image format (e.g. {@code "image/png"},
     *             {@code "image/jpeg"})
     * @return the data URL string representing the canvas content
     */
    String toDataURL(String type);
}
